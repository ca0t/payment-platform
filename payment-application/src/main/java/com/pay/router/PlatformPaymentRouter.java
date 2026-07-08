package com.pay.router;

import com.pay.adapter.ChannelRegistry;
import com.pay.channel.ChannelCapability;
import com.pay.domain.entity.PlatformBillRouteConfigDO;
import com.pay.domain.entity.PlatformDeductRuleConfigDO;
import com.pay.domain.enums.mode.PayMode;
import com.pay.exception.NoMatchedPayModeException;
import com.pay.exception.PaymentException;
import com.pay.mapper.PlatformBillRouteConfigMapper;
import com.pay.mapper.PlatformDeductRuleConfigMapper;
import com.pay.mapper.PlatformPayOrderMapper;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

/**
 * 支付路由引擎。
 *
 * <p>职责：
 * <ul>
 *   <li>按调用方指定通道或账单路由规则，选出最终通道。</li>
 *   <li>结合通道能力和前端环境，解析最终支付模式。</li>
 *   <li>在需要时校验代扣次数、失败次数和强制扣款开关。</li>
 * </ul>
 *
 * <p>边界：
 * <ul>
 *   <li>调用方决定支付金额、账单和候选通道。</li>
 *   <li>路由器只负责“选通道 + 选模式”，不直接落单。</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlatformPaymentRouter {

	private final ChannelRegistry channelRegistry;
	private final PlatformBillRouteConfigMapper platformBillRouteConfigMapper;
	private final PlatformDeductRuleConfigMapper platformDeductRuleConfigMapper;
	private final PlatformPayOrderMapper platformPayOrderMapper;

	/**
	 * 路由决策结果。
	 */
	@Getter
	public static class RouteDecision {
		private final String channelCode;
		private final PayMode payMode;
		private final boolean forceDeduct;

		private RouteDecision(String channelCode, PayMode payMode, boolean forceDeduct) {
			this.channelCode = channelCode;
			this.payMode = payMode;
			this.forceDeduct = forceDeduct;
		}

		public static RouteDecision of(String channelCode, PayMode payMode) {
			return new RouteDecision(channelCode, payMode, false);
		}

		public static RouteDecision of(String channelCode, PayMode payMode, boolean forceDeduct) {
			return new RouteDecision(channelCode, payMode, forceDeduct);
		}
	}

	/**
	 * 路由上下文，由调用方填充。
	 */
	@Getter
	public static class PayContext {
		private final boolean wechatEnv;
		private final boolean alipayEnv;
		private final boolean quickPayEnabled;   // 用户是否开启免密/快捷支付
		private final PayMode payMode;

		public PayContext(boolean wechatEnv, boolean alipayEnv, boolean quickPayEnabled, PayMode payMode) {
			this.wechatEnv = wechatEnv;
			this.alipayEnv = alipayEnv;
			this.quickPayEnabled = quickPayEnabled;
			this.payMode = payMode;
		}

		public static PayContext defaultContext() {
			return new PayContext(false, false, false, null);
		}
	}

	/**
	 * 对调用方指定的通道直接做模式决策。
	 *
	 * @param channelCode 通道编码
	 * @param ctx 路由上下文
	 * @return 路由结果
	 */
	public RouteDecision route(String channelCode, PayContext ctx) {
		return route(channelCode, ctx, false);
	}

	/**
	 * 在账单路由范围内校验指定通道是否可用。
	 *
	 * @param billType 账单类型
	 * @param bizBillNo 业务账单号
	 * @param channelCode 指定通道
	 * @param ctx 路由上下文
	 * @return 路由结果
	 */
	public RouteDecision routeSpecifiedChannel(String billType, String bizBillNo, String channelCode, PayContext ctx) {
		if (findRouteConfig(billType, channelCode) == null) {
			return route(channelCode, ctx, false);
		}
		ensureRouteAllowed(findDeductRule(channelCode), requireBizBillNo(bizBillNo), channelCode);
		return route(channelCode, ctx, false);
	}

	/**
	 * 执行强制扣款路由。
	 *
	 * @param billType 账单类型
	 * @param bizBillNo 业务账单号
	 * @param channelCode 指定通道
	 * @param ctx 路由上下文
	 * @return 强制扣款路由结果
	 */
	public RouteDecision forceRoute(String billType, String bizBillNo, String channelCode, PayContext ctx) {
		if (billType == null || billType.trim().isEmpty()) {
			throw new PaymentException("INVALID_PARAM", "强制扣款必须提供 billType");
		}
		if (findRouteConfig(billType, channelCode) == null) {
			throw new PaymentException("NOT_FOUND", "未找到强制扣款对应的路由规则: " + billType + " -> " + channelCode);
		}
		PlatformDeductRuleConfigDO deductRule = findDeductRule(channelCode);
		if (deductRule == null || !Boolean.TRUE.equals(deductRule.getSupportForceDeduct())) {
			throw new PaymentException("FORCE_DEDUCT_NOT_ALLOWED", "当前通道未开启强制扣款: " + channelCode);
		}
		requireBizBillNo(bizBillNo);
		return route(channelCode, ctx, true);
	}

	private RouteDecision route(String channelCode, PayContext ctx, boolean forceDeduct) {
		if (channelCode == null || channelCode.trim().isEmpty()) {
			throw new PaymentException("MISSING_CHANNEL_CODE", "channelCode 参数不能为空");
		}

		ChannelRegistry.AdapterWithConfig adapter = channelRegistry.get(channelCode);
		PayMode mode = resolvePayMode(adapter.capability(), ctx);

		log.debug("[platform] [Router] 通道路由决策: channel={} resolvedMode={} forceDeduct={}", channelCode, mode, forceDeduct);
		return RouteDecision.of(channelCode, mode, forceDeduct);
	}

	/**
	 * 根据账单类型查路由配置，再选择第一个可用通道。
	 *
	 * @param billType 账单类型
	 * @param bizBillNo 业务账单号
	 * @param ctx 路由上下文
	 * @return 路由结果
	 */
	public RouteDecision routeByBillType(String billType, String bizBillNo, PayContext ctx) {
		String normalizedBizBillNo = requireBizBillNo(bizBillNo);
		List<PlatformBillRouteConfigDO> routes = platformBillRouteConfigMapper.selectByBillType(billType);
		if (routes.isEmpty()) {
			throw new PaymentException("NO_ROUTE_FOR_BILL_TYPE", "账单类型未配置路由: " + billType);
		}
		for (PlatformBillRouteConfigDO route : routes) {
			RouteBlockReason blockReason = resolveBlockReason(findDeductRule(route.getChannelCode()), normalizedBizBillNo, route.getChannelCode());
			if (blockReason == null) {
				return route(route.getChannelCode(), ctx, false);
			}
			log.info("[platform] [Router] 通道路由跳过: billType={} bizBillNo={} channel={} reason={}",
					billType, normalizedBizBillNo, route.getChannelCode(), blockReason.message);
		}
		throw new PaymentException("NO_AVAILABLE_ROUTE_CHANNEL",
				"当前账单所有路由通道均已达到代扣限制: " + billType + "/" + normalizedBizBillNo);
	}

	// ─── Private helpers ──────────────────────────────────────────────────

	/**
	 * 查询账单类型与通道的显式路由配置。
	 *
	 * @param billType 账单类型
	 * @param channelCode 通道编码
	 * @return 命中的路由配置；未命中时返回 {@code null}
	 */
	private PlatformBillRouteConfigDO findRouteConfig(String billType, String channelCode) {
		if (billType == null || billType.trim().isEmpty() || channelCode == null || channelCode.trim().isEmpty()) {
			return null;
		}
		return platformBillRouteConfigMapper.selectByBillTypeAndChannelCode(billType.trim(), channelCode.trim());
	}

	/**
	 * 查询通道代扣规则。
	 *
	 * @param channelCode 通道编码
	 * @return 通道代扣规则；未配置时返回 {@code null}
	 */
	private PlatformDeductRuleConfigDO findDeductRule(String channelCode) {
		if (channelCode == null || channelCode.trim().isEmpty()) {
			return null;
		}
		return platformDeductRuleConfigMapper.selectByChannelCode(channelCode.trim()).orElse(null);
	}

	/**
	 * 校验通道当前是否仍允许参与本次路由。
	 *
	 * @param deductRule 通道代扣规则
	 * @param bizBillNo 业务账单号
	 * @param channelCode 通道编码
	 */
	private void ensureRouteAllowed(PlatformDeductRuleConfigDO deductRule, String bizBillNo, String channelCode) {
		RouteBlockReason blockReason = resolveBlockReason(deductRule, bizBillNo, channelCode);
		if (blockReason != null) {
			throw new PaymentException("CHANNEL_ROUTE_LIMIT_REACHED",
					"通道已达到代扣限制: " + channelCode + "，" + blockReason.message);
		}
	}

	/**
	 * 根据日/月次数限制计算路由阻断原因。
	 *
	 * @param deductRule 通道代扣规则
	 * @param bizBillNo 业务账单号
	 * @param channelCode 通道编码
	 * @return 阻断原因；未命中限制时返回 {@code null}
	 */
	private RouteBlockReason resolveBlockReason(PlatformDeductRuleConfigDO deductRule, String bizBillNo, String channelCode) {
		// 未配置代扣规则则不做次数限制
		if (deductRule == null) {
			return null;
		}
		LocalDateTime now = LocalDateTime.now();
		// 计算当日时间区间（[dayStart, nextDayStart)）
		LocalDateTime dayStart = now.toLocalDate().atStartOfDay();
		LocalDateTime nextDayStart = dayStart.plusDays(1);
		// 计算当月时间区间（[monthStart, nextMonthStart)）
		LocalDateTime monthStart = YearMonth.from(now).atDay(1).atStartOfDay();
		LocalDateTime nextMonthStart = monthStart.plusMonths(1);

		// 检查日扣款总次数是否超限
		long dailyAttempts = platformPayOrderMapper.countAttempts(bizBillNo, channelCode, dayStart, nextDayStart);
		if (deductRule.getDailyLimit() != null && dailyAttempts >= deductRule.getDailyLimit()) {
			return new RouteBlockReason("单笔账单日扣款次数已达上限");
		}

		// 检查日失败次数是否超限（频繁失败可能引发风控）
		long dailyFailedAttempts = platformPayOrderMapper.countFailedAttempts(bizBillNo, channelCode, dayStart, nextDayStart);
		if (deductRule.getDailyFailLimit() != null && dailyFailedAttempts >= deductRule.getDailyFailLimit()) {
			return new RouteBlockReason("单笔账单日扣款失败次数已达上限");
		}

		// 检查月扣款总次数是否超限
		long monthlyAttempts = platformPayOrderMapper.countAttempts(bizBillNo, channelCode, monthStart, nextMonthStart);
		if (deductRule.getMonthlyLimit() != null && monthlyAttempts >= deductRule.getMonthlyLimit()) {
			return new RouteBlockReason("单笔账单月扣款次数已达上限");
		}

		// 检查月失败次数是否超限
		long monthlyFailedAttempts = platformPayOrderMapper.countFailedAttempts(bizBillNo, channelCode, monthStart, nextMonthStart);
		if (deductRule.getMonthlyFailLimit() != null && monthlyFailedAttempts >= deductRule.getMonthlyFailLimit()) {
			return new RouteBlockReason("单笔账单月扣款失败次数已达上限");
		}
		// 未命中任何限制，允许路由
		return null;
	}

	/**
	 * 校验并规范化账单号。
	 *
	 * @param bizBillNo 业务账单号
	 * @return 去除首尾空格后的账单号
	 */
	private String requireBizBillNo(String bizBillNo) {
		if (bizBillNo == null || bizBillNo.trim().isEmpty()) {
			throw new PaymentException("MISSING_BIZ_BILL_NO", "当前路由规则必须提供 bizBillNo");
		}
		return bizBillNo.trim();
	}

	/**
	 * 结合通道能力与前端上下文决定最终支付模式。
	 *
	 * @param cap 通道能力声明
	 * @param ctx 路由上下文
	 * @return 最终支付模式
	 */
	private PayMode resolvePayMode(ChannelCapability cap, PayContext ctx) {
		// 调用方已明确指定支付模式时，校验通道是否支持后直接使用
		if (ctx.getPayMode() != null) {
			if (!cap.supportsPayMode(ctx.getPayMode())) {
				throw new PaymentException("INVALID_PARAM",
						"当前通道不支持支付方式: " + ctx.getPayMode().name());
			}
			return ctx.getPayMode();
		}
		// 原生钱包优先：在微信/支付宝环境内尽量唤起原生 JSAPI/小程序支付体验
		if (cap.supportsPayMode(PayMode.WECHAT_PAY) && ctx.isWechatEnv()) {
			return PayMode.WECHAT_PAY;
		}
		if (cap.supportsPayMode(PayMode.ALIPAY_REDIRECT) && ctx.isAlipayEnv()) {
			return PayMode.ALIPAY_REDIRECT;
		}
		// 直接代扣（绑卡后免密扣款）
		if (cap.supportsPayMode(PayMode.DIRECT_PAY)) {
			return PayMode.DIRECT_PAY;
		}
		// 短信验证码代扣
		if (cap.supportsPayMode(PayMode.SMS_PAY)) {
			return PayMode.SMS_PAY;
		}
		// 通道无任何匹配的支付模式
		throw new NoMatchedPayModeException(cap.getChannelCode());
	}

	private static class RouteBlockReason {
		private final String message;

		private RouteBlockReason(String message) {
			this.message = message;
		}
	}
}
