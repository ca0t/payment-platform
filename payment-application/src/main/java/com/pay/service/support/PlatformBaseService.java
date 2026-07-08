package com.pay.service.support;


import com.pay.channel.*;
import com.pay.domain.entity.PlatformBindCardDO;
import com.pay.domain.entity.PlatformBindOrderDO;
import com.pay.domain.entity.PlatformPayOrderDO;
import com.pay.domain.entity.PlatformPayoutOrderDO;
import com.pay.domain.entity.PlatformRefundOrderDO;
import com.pay.domain.enums.mode.OpLogSourceMode;
import com.pay.domain.enums.type.OpLogType;
import com.pay.oplog.PlatformOpLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * 应用服务公共基类。
 *
 * <p>职责：
 * <ul>
 *   <li>统一执行通道调用，兜底空返回和运行时异常。</li>
 *   <li>统一记录业务请求日志和通道响应日志。</li>
 *   <li>统一构造支付、绑卡、退款、代付的快照对象。</li>
 * </ul>
 *
 * <p>边界：
 * <ul>
 *   <li>这里只提供通用基础能力，不承载具体业务判断。</li>
 *   <li>具体状态推进、补偿注册和通知逻辑由上层服务负责。</li>
 * </ul>
 */
@Slf4j
@Service
public class PlatformBaseService {
	@Autowired
	protected PlatformOpLogService platformOpLogService;

	/**
	 * 执行通道调用并统一记录响应日志。
	 *
	 * @param logId 操作日志主键
	 * @param supplier 实际的通道调用逻辑
	 * @return 通道标准结果；若通道返回空或抛异常，则返回失败结果
	 */
	public ChannelResult execute(long logId, Supplier<ChannelResult> supplier) {
		long start = System.currentTimeMillis();
		ChannelResult result = null;
		try {
			result = supplier.get();
			if (Objects.isNull(result)) {
				log.warn("channel adapter returned null result, logId={}", logId);
				result = ChannelResult.failed("UNKNOWN", "", "", "NULL_RESULT", "通道返回空结果", null);
			}
			return result;
		} catch (Exception e) {
			log.info("execute error: {}", e.getMessage(), e);
			result = ChannelResult.failed("UNKNOWN", "", "", "EXECUTE_ERROR", e.getMessage(), null);
		} finally {
			if (Objects.nonNull(result)) {
				platformOpLogService.logChannelResponse(logId, result, System.currentTimeMillis() - start);
			}
		}
		return result;
	}

	/**
	 * 记录业务请求日志。
	 *
	 * @param bizNo 业务单号
	 * @param opType 操作类型
	 * @param channelCode 通道编码
	 * @param bizRequest 业务请求体
	 * @return 操作日志主键
	 */
	public long saveLog(String bizNo, OpLogType opType, String channelCode, Object bizRequest) {
		return saveLog(bizNo, opType, channelCode, bizRequest, null);
	}

	/**
	 * 记录业务请求日志，支持带操作者信息。
	 *
	 * @param bizNo 业务单号
	 * @param opType 操作类型
	 * @param channelCode 通道编码
	 * @param bizRequest 业务请求体
	 * @param operatorUserId 操作者标识
	 * @return 操作日志主键
	 */
	public long saveLog(String bizNo, OpLogType opType, String channelCode, Object bizRequest, String operatorUserId) {
		return platformOpLogService.logBizRequest(bizNo,
				opType,
				OpLogSourceMode.BUSINESS,
				channelCode,
				bizRequest,
				operatorUserId);
	}

	/**
	 * 构造支付快照，作为通道调用和日志记录时的上下文副本。
	 *
	 * @param payOrder 支付订单
	 * @param subject 交易标题
	 * @return 支付快照；原对象为空时返回 {@code null}
	 */
	protected PayOrderSnapshot buildPayOrderSnapshot(PlatformPayOrderDO payOrder, String subject) {
		if (payOrder == null) {
			return null;
		}
		return PayOrderSnapshot.builder()
				.payNo(payOrder.getPayNo())
				.bizPayNo(payOrder.getBizPayNo())
				.bizBillNo(payOrder.getBizBillNo())
				.bizOrderNo(payOrder.getBizOrderNo())
				.amount(payOrder.getThisAmount())
				.channelCode(payOrder.getChannelCode())
				.payMode(payOrder.getPayMode())
				.userId(payOrder.getUserId())
				.userCardId(payOrder.getUserCardId())
				.channelTraceNo(payOrder.getChannelTraceNo())
				.notifyUrl(payOrder.getNotifyUrl())
				.subject(subject)
				.remark(payOrder.getRemark())
				.paidAt(payOrder.getPaidAt())
				.createdAt(payOrder.getCreatedAt())
				.updatedAt(payOrder.getUpdatedAt())
				.build();
	}

	/**
	 * 构造绑卡结果持久化后的银行卡快照。
	 *
	 * @param card 已绑定银行卡记录
	 * @return 银行卡快照；原对象为空时返回 {@code null}
	 */
	protected BindCardSnapshot buildBindCardSnapshot(PlatformBindCardDO card) {
		if (card == null) {
			return null;
		}
		return BindCardSnapshot.builder()
				.userCardId(card.getId())
				.userId(card.getUserId())
				.channelCode(card.getChannelCode())
				.bindOrderNo(card.getBindOrderNo())
				.authCode(card.getAuthCodeEnc())
				.bankCardNoMask(card.getBankCardNoMask())
				.userName(card.getUserName())
				.mobile(card.getMobile())
				.bankName(card.getBankName())
				.bankCode(card.getBankCode())
				.bankCardCode(card.getBankCardCode())
				.bankCardCnaps(card.getBankCardCnaps())
				.cardType(card.getCardType())
				.payTypeLabel(card.getPayTypeLabel())
				.boundAt(card.getBoundAt())
				.build();
	}

	/**
	 * 构造绑卡订单快照，供通道确认、查询和结果回放使用。
	 *
	 * @param bindOrder 绑卡订单
	 * @return 绑卡订单快照；原对象为空时返回 {@code null}
	 */
	protected BindOrderSnapshot buildBindOrderSnapshot(PlatformBindOrderDO bindOrder) {
		if (bindOrder == null) {
			return null;
		}
		return BindOrderSnapshot.builder()
				.bindOrderNo(bindOrder.getBindOrderNo())
				.userId(bindOrder.getUserId())
				.groupNo(bindOrder.getGroupNo())
				.channelCode(bindOrder.getChannelCode())
				.bindMode(bindOrder.getBindMode())
				.routeIndex(bindOrder.getRouteIndex())
				.status(bindOrder.getStatus())
				.action(bindOrder.getAction())
				.channelTraceNo(bindOrder.getChannelTraceNo())
				.redirectUrl(bindOrder.getRedirectUrl())
				.sceneParams(bindOrder.getSceneParams())
				.bankCardNoMask(bindOrder.getBankCardNoMask())
				.cardType(bindOrder.getCardType())
				.authCode(bindOrder.getAuthCode())
				.failReason(bindOrder.getFailReason())
				.createdAt(bindOrder.getCreatedAt())
				.updatedAt(bindOrder.getUpdatedAt())
				.build();
	}

	/**
	 * 构造退款订单快照。
	 *
	 * @param refundOrder 退款订单
	 * @return 退款快照；原对象为空时返回 {@code null}
	 */
	protected RefundOrderSnapshot buildRefundOrderSnapshot(PlatformRefundOrderDO refundOrder) {
		if (refundOrder == null) {
			return null;
		}
		return RefundOrderSnapshot.builder()
				.refundNo(refundOrder.getRefundNo())
				.payNo(refundOrder.getPayNo())
				.refundAmount(refundOrder.getRefundAmount())
				.channelCode(refundOrder.getChannelCode())
				.channelTraceNo(refundOrder.getChannelTraceNo())
				.refundReason(refundOrder.getRefundReason())
				.createdAt(refundOrder.getCreatedAt())
				.updatedAt(refundOrder.getUpdatedAt())
				.build();
	}

	/**
	 * 构造代付订单快照。
	 *
	 * @param payoutOrder 代付订单
	 * @return 代付快照；原对象为空时返回 {@code null}
	 */
	protected PayoutOrderSnapshot buildPayoutOrderSnapshot(PlatformPayoutOrderDO payoutOrder) {
		if (payoutOrder == null) {
			return null;
		}
		return PayoutOrderSnapshot.builder()
				.payoutNo(payoutOrder.getPayoutNo())
				.bizOrderNo(payoutOrder.getBizOrderNo())
				.attemptNo(payoutOrder.getAttemptNo())
				.userId(payoutOrder.getUserId())
				.bankCardId(payoutOrder.getBankCardId())
				.amount(payoutOrder.getAmount())
				.channelCode(payoutOrder.getChannelCode())
				.channelTraceNo(payoutOrder.getChannelTraceNo())
				.createdAt(payoutOrder.getCreatedAt())
				.updatedAt(payoutOrder.getUpdatedAt())
				.build();
	}
}
