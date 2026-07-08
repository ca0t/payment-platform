package com.pay.service.bind;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.pay.adapter.ChannelRegistry;
import com.pay.open.admin.dto.response.BindRouteConfigResponse;
import com.pay.channel.BindCardSnapshot;
import com.pay.channel.BindRequest;
import com.pay.channel.ChannelResult;
import com.pay.domain.entity.*;
import com.pay.domain.entity.PlatformOpLogDO;
import com.pay.domain.enums.mode.BindMode;
import com.pay.domain.enums.action.BindNextAction;
import com.pay.domain.enums.status.CardStatus;
import com.pay.domain.enums.type.OpLogType;
import com.pay.exception.PaymentException;
import com.pay.mapper.PlatformBindGroupMapper;
import com.pay.mapper.PlatformBindRouteConfigMapper;
import com.pay.mapper.PlatformChannelSupportedBankMapper;
import com.pay.mapper.PlatformOpLogMapper;
import com.pay.mapper.PlatformBindOrderMapper;
import com.pay.mapper.PlatformBindCardMapper;
import com.pay.service.bind.command.*;
import com.pay.service.bind.result.BindBankCardInfo;
import com.pay.service.bind.result.BindResult;
import com.pay.service.bind.result.UnbindResult;
import com.pay.service.bind.result.VerifyBindCmd;
import com.pay.service.result.PlatformResultNotificationService;
import com.pay.service.process.PlatformProcessResult;
import com.pay.service.result.PlatformResultProcessor;
import com.pay.service.result.PlatformResultSideEffectService;
import com.pay.service.support.PlatformBaseService;
import com.pay.util.PlatformOrderNoGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static com.pay.util.PlatformValueUtils.maskBankCardNo;
import static com.pay.util.PlatformValueUtils.required;

/**
 * 绑卡应用服务。
 *
 * <p>职责：
 * <ul>
 *   <li>创建绑卡组，固化一次绑卡流程的路由快照。</li>
 *   <li>按路由顺序发起单通道绑卡，并处理确认、查询和外部结果。</li>
 *   <li>在绑卡成功后持久化绑卡记录，推进绑卡组整体状态。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformBindService extends PlatformBaseService {

	private final PlatformBindOrderMapper bindOrderMapper;
	private final PlatformBindCardMapper userCardMapper;
	private final PlatformBindRouteConfigMapper platformBindRouteConfigMapper;
	private final PlatformBindGroupMapper platformBindGroupMapper;
	private final PlatformChannelSupportedBankMapper platformChannelSupportedBankMapper;
	private final ChannelRegistry channelRegistry;
	private final PlatformResultProcessor platformResultProcessor;
	private final PlatformResultSideEffectService platformResultSideEffectService;
	private final PlatformResultNotificationService platformResultNotificationService;
	private final PlatformBankCardSupportService platformBankCardSupportService;
	private final PlatformOrderNoGenerator orderNoGen;
	private final PlatformOpLogMapper platformOpLogMapper;

	/**
	 * 创建一组新的绑卡流程上下文。
	 *
	 * @param cmd 创建绑卡组命令
	 * @return 初始绑卡结果
	 */
	@Transactional
	public BindResult createBindGroup(CreateBindGroupCmd cmd) {
		List<BindRouteConfigResponse> bindRoutes = loadEnabledBindRoutes();
		String routeSnapshot = bindRoutes.stream().map(BindRouteConfigResponse::getChannelCode).collect(Collectors.joining(","));
		validateChangeGroup(cmd);
		invalidatePreviousProcessingGroups(cmd, routeSnapshot);

		PlatformBindGroupDO group = new PlatformBindGroupDO();
		group.setGroupNo(orderNoGen.generateBindGroupNo());
		group.setUserId(cmd.getUserId());
		group.setBankCardNoEnc(cmd.getBankCardNo());
		group.setBankCardNoMask(cmd.getBankCardNo());
		group.setBankName(cmd.getBankName());
		group.setBankBranchName(cmd.getBankBranchName());
		group.setBankShortName(cmd.getBankShortName());
		group.setBankCodeSnapshot(cmd.getBankCodeSnapshot());
		group.setMobile(cmd.getMobile());
		group.setUserName(cmd.getUserName());
		group.setIdCardNoEnc(StringUtils.trimToNull(cmd.getIdCardNo()));
		group.setCardType(cmd.getCardType());
		group.setChangeGroupNo(StringUtils.trimToNull(cmd.getChangeGroupNo()));
		group.setRouteSnapshot(routeSnapshot);
		group.setTotalChannels(bindRoutes.size());
		group.setTriedChannels(0);
		group.setSuccessChannels(0);
		group.setStatus(ChannelResult.Status.INIT);
		platformBindGroupMapper.insert(group);
		return BindResult.builder()
				.groupNo(group.getGroupNo())
				.currentChannelCode(bindRoutes.get(0).getChannelCode())
				.status(ChannelResult.Status.SUCCESS)
				.nextAction(BindNextAction.INITIATE_NEXT)
				.message("绑卡组流程已创建")
				.currentRouteIndex(1)
				.completedChannels(0)
				.successChannels(0)
				.totalChannels(bindRoutes.size())
				.bindRoutes(bindRoutes)
				.bankCardInfo(BindBankCardInfo.builder()
						.bankCardNoMask(group.getBankCardNoMask())
						.bankName(group.getBankName())
						.bankShortName(group.getBankShortName())
						.build())
				.build();
	}

	/**
	 * 发起单个通道的绑卡。
	 * 组内绑卡场景下会校验当前通道是否符合路由快照顺序，并阻止存在挂起子单时重复推进。
	 */
	public BindResult initiateBind(InitiateBindCmd cmd) {
		PlatformBindGroupDO group = resolveBindGroup(cmd);
		String channelCode = requireChannelCode(cmd.getChannelCode());
		// 组内绑卡场景：校验当前通道是否符合路由快照中的顺序
		if (group != null) {
			validateGroupChannelOrder(group, channelCode);
		}
		PlatformBindGroupDO bindContext = group == null ? buildStandaloneBindContext(cmd, channelCode) : group;

		// 组终态校验：已终态的绑卡组不允许继续发起
		if (Objects.equals(ChannelResult.Status.SUCCESS, bindContext.getStatus())
				|| Objects.equals(ChannelResult.Status.FAILED, bindContext.getStatus())) {
			throw new PaymentException("GROUP_FINALIZED", "绑卡组已终态，不可再发起: " + bindContext.getStatus());
		}
		if (group != null) {
			// 更新组快照（银行信息、证件号等）以反映本次发起的最新入参
			updateGroupSnapshotForBind(group, cmd);
		}

		// 当前是否有挂起子单（PROCESSING 且 currentBindOrderNo 不空）
		PlatformBindOrderDO pending = resolveCurrentPendingBindOrder(bindContext);
		if (pending != null) {
			throw new PaymentException("GROUP_BLOCKED",
					"当前通道仍在处理中，请先完成或等待结果: " + pending.getBindOrderNo());
		}

		// 通道顺序校验：前端指定的 channelCode 必须是路由快照中"下一个未尝试"的通道
		List<String> routes = parseRouteSnapshot(bindContext.getRouteSnapshot());
		String targetChannelCode = required(cmd.getChannelCode(), "组内绑卡必须指定 channelCode");
		validateChannelSequence(bindContext, routes, targetChannelCode);

		// 创建绑卡子单记录，后续步骤基于此子单执行
		PlatformBindOrderDO bindOrder = createBindOrder(bindContext, cmd, channelCode, resolveRouteIndex(bindContext, channelCode));
		// 校验通道是否支持当前绑卡模式（如 SMS_VERIFY、REDIRECT_H5 等）
		if (!isBindModeSupported(bindOrder)) {
			String reason = buildUnsupportedBindModeReason(bindOrder);
			bindOrderMapper.updateToFailed(bindOrder.getBindOrderNo(), reason, null, null);
			return settleInitiateResult(bindContext, bindOrder,
					ChannelResult.failed(channelCode, bindOrder.getBindOrderNo(), "", "BIND_MODE_UNSUPPORTED", reason, null));
		}
		// 解析银行卡支持性，不支持时跳过当前通道
		ResolvedBankSupport bankSupport = resolveBankSupport(bindContext, bindOrder);
		if (!bankSupport.isSupported()) {
			String reason = buildUnsupportedReason(bindOrder, bankSupport);
			bindOrderMapper.updateToSkipped(bindOrder.getBindOrderNo(), reason);
			return settleInitiateResult(bindContext, bindOrder,
					ChannelResult.skipped(channelCode, bindOrder.getBindOrderNo(), "", "BANK_CARD_UNSUPPORTED", reason, null));
		}

		// 调用通道适配器发起绑卡
		ChannelResult channelResult = initiateSingleChannel(bindContext, bindOrder, cmd, bankSupport);
		PlatformProcessResult platformProcessResult = platformResultProcessor.processBindResult(bindOrder.getBindOrderNo(), channelResult);
		platformResultSideEffectService.apply(platformProcessResult, channelResult);

		// 通道返回成功时立即持久化绑卡记录
		if (channelResult.getStatus() == ChannelResult.Status.SUCCESS) {
			persistCard(bindOrder, channelResult, bindOrder.getBindMode(), bindContext, bankSupport);
		}
		return settleInitiateResult(bindContext, bindOrder, channelResult);
	}

	/**
	 * 短信验证码确认绑卡。
	 * 当前通道确认结束后，仅更新当前通道状态，后续是否进入下一通道由前端显式控制。
	 */
	@Transactional
	public BindResult confirmBind(ConfirmBindCmd cmd) {
		PlatformBindOrderDO bindOrder = bindOrderMapper.selectByBindOrderNo(cmd.getBindOrderNo())
				.orElseThrow(() -> new PaymentException("ORDER_NOT_FOUND",
						"BindOrder not found: " + cmd.getBindOrderNo()));
		if (StringUtils.isBlank(cmd.getSmsCode()) && StringUtils.isBlank(cmd.getAmount())) {
			throw new PaymentException("INVALID_PARAM", "短信验证码或打款金额不能为空");
		}
		long logId = saveLog(cmd.getBindOrderNo(), OpLogType.BIND_CONFIRM, bindOrder.getChannelCode(), cmd, cmd.getOperatorUserId());

		if (!Objects.equals(ChannelResult.Status.PROCESSING, bindOrder.getStatus())
				|| !Objects.equals(BindNextAction.INPUT_CODE, bindOrder.getAction())) {
			throw new PaymentException("INVALID_STATE",
					"当前绑卡状态不在 INPUT_CODE : " + bindOrder.getStatus() + "/" + bindOrder.getAction());
		}

		ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(bindOrder.getChannelCode());
		BindRequest req = BindRequest.builder()
				.bindOrderNo(cmd.getBindOrderNo())
				.userId(bindOrder.getUserId())
				.channelCode(bindOrder.getChannelCode())
				.smsCode(cmd.getSmsCode())
				.channelTraceNo(bindOrder.getChannelTraceNo())
				.bindOrderSnapshot(buildBindOrderSnapshot(bindOrder))
				.extra(cmd.getExtra())
				.config(ac.getConfig())
				.clientIp(cmd.getClientIp())
				.logId(logId)
				.build();

		ChannelResult channelResult = execute(logId, () -> ac.getAdapter().confirmBind(req));
		PlatformProcessResult platformProcessResult = platformResultProcessor.processBindResult(cmd.getBindOrderNo(), channelResult);
		platformResultSideEffectService.apply(platformProcessResult, channelResult);

		log.info("[platform] [BindService] 确认绑卡: bindOrderNo={}, status={}", cmd.getBindOrderNo(), channelResult.getStatus());
		return platformProcessResult.isStateChanged()
				? settleGroupAfterExternalResult(cmd.getBindOrderNo(), channelResult)
				: enrichBindResult(bindOrder.getGroupNo(), cmd.getBindOrderNo(), channelResult);
	}

	/**
	 * 主动查询绑卡结果。
	 *
	 * @param cmd 绑卡查询命令
	 * @return 绑卡结果
	 */
	public BindResult queryBind(QueryBindCmd cmd) {
		PlatformBindOrderDO bindOrder = bindOrderMapper.selectByBindOrderNo(cmd.getBindOrderNo())
				.orElseThrow(() -> new PaymentException("ORDER_NOT_FOUND",
						"绑卡订单不存在: " + cmd.getBindOrderNo()));

		if (cmd.getUserId() != null && !Objects.equals(cmd.getUserId(), bindOrder.getUserId())) {
			throw new PaymentException("ORDER_NOT_FOUND", "绑卡订单不存在: " + cmd.getBindOrderNo());
		}

		long logId = saveLog(cmd.getBindOrderNo(), OpLogType.BIND_QUERY, bindOrder.getChannelCode(), cmd, cmd.getOperatorUserId());
		ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(bindOrder.getChannelCode());
		BindRequest req = BindRequest.builder()
				.bindOrderNo(bindOrder.getBindOrderNo())
				.userId(bindOrder.getUserId())
				.channelCode(bindOrder.getChannelCode())
				.channelTraceNo(bindOrder.getChannelTraceNo())
				.bindOrderSnapshot(buildBindOrderSnapshot(bindOrder))
				.bindCardSnapshot(resolveBindCardSnapshot(bindOrder))
				.logId(logId)
				.config(ac.getConfig())
				.extra(cmd.getExtra())
				.build();

		ChannelResult channelResult = execute(logId, () -> ac.getAdapter().queryBind(req));
		PlatformProcessResult platformProcessResult = platformResultProcessor.processBindResult(cmd.getBindOrderNo(), channelResult);
		platformResultSideEffectService.apply(platformProcessResult, channelResult);

		log.info("[platform] [BindService] 主动查询绑卡结果: bindOrderNo={}, status={}",
				cmd.getBindOrderNo(), channelResult.getStatus());
		return platformProcessResult.isStateChanged()
				? settleGroupAfterExternalResult(cmd.getBindOrderNo(), channelResult)
				: enrichBindResult(bindOrder.getGroupNo(), cmd.getBindOrderNo(), channelResult);
	}


	//————————————————————————辅助方法————————————————————————

	private void invalidatePreviousProcessingGroups(CreateBindGroupCmd cmd, String routeSnapshot) {
		List<PlatformBindGroupDO> processingGroups = platformBindGroupMapper.selectProcessingGroupsByCreateParams(
				cmd.getUserId(), cmd.getBankCardNo(), routeSnapshot, StringUtils.trimToNull(cmd.getBankCodeSnapshot()));
		if (ObjectUtils.isEmpty(processingGroups)) {
			return;
		}

		List<String> groupNos = processingGroups.stream()
				.map(PlatformBindGroupDO::getGroupNo)
				.filter(Objects::nonNull)
				.distinct()
				.collect(Collectors.toList());
		if (ObjectUtils.isEmpty(groupNos)) {
			return;
		}

		String failReason = "重复创建绑卡组作废，等待新绑卡组接管";
		int failedOrders = bindOrderMapper.forceFailByGroupNos(groupNos, failReason);
		int failedGroups = platformBindGroupMapper.invalidateByGroupNos(groupNos, failReason);
		log.info("[platform] [BindService] 创建绑卡组前已作废同参处理中旧组: userId={}, bankCardNo={}, routeSnapshot={}, groupNos={}, failedGroups={}, failedOrders={}",
				cmd.getUserId(), maskBankCardNo(cmd.getBankCardNo()), routeSnapshot, groupNos, failedGroups, failedOrders);
	}

	private void validateChangeGroup(CreateBindGroupCmd cmd) {
		String changeGroupNo = StringUtils.trimToNull(cmd.getChangeGroupNo());
		if (ObjectUtils.isEmpty(changeGroupNo)) {
			return;
		}
		PlatformBindGroupDO oldGroup = platformBindGroupMapper.selectByGroupNo(changeGroupNo)
				.orElseThrow(() -> new PaymentException("CHANGE_GROUP_NOT_FOUND", "换绑来源组不存在: " + changeGroupNo));
		if (!Objects.equals(oldGroup.getUserId(), cmd.getUserId())) {
			throw new PaymentException("CHANGE_GROUP_NOT_FOUND", "换绑来源组不存在: " + changeGroupNo);
		}

		if (!Objects.equals(ChannelResult.Status.SUCCESS, oldGroup.getStatus())) {
			throw new PaymentException("CHANGE_GROUP_NOT_SUCCESS", "换绑来源组不是成功状态: " + oldGroup.getStatus());
		}
	}

	private List<BindRouteConfigResponse> loadEnabledBindRoutes() {
		List<BindRouteConfigResponse> bindRoutes = platformBindRouteConfigMapper.selectAllOrderBySort().stream()
				.filter(item -> Objects.equals(1, item.getStatus()))
				.map(this::toBindRouteConfigResponse)
				.collect(Collectors.toList());
		if (bindRoutes.isEmpty()) {
			throw new PaymentException("NO_BIND_ROUTE", "未配置可用的绑卡路由");
		}
		return bindRoutes;
	}

	private BindRouteConfigResponse toBindRouteConfigResponse(PlatformBindRouteConfigDO item) {
		BindRouteConfigResponse response = new BindRouteConfigResponse();
		response.setChannelCode(item.getChannelCode());
		response.setEnabled(Objects.equals(1, item.getStatus()));
		response.setSort(item.getSort());
		response.setUpdatedBy(item.getUpdatedBy());
		response.setUpdatedAt(item.getUpdatedAt());
		try {
			ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(item.getChannelCode());
			response.setChannelName(ac.getConfig() == null ? item.getChannelCode() : ac.getConfig().getChannelName());
			response.setSupportBindModes(ac.getConfig() == null || ac.getConfig().getBindModes() == null
					? Collections.emptyList()
					: new ArrayList<>(ac.getConfig().getBindModes()));
		} catch (Exception ex) {
			response.setChannelName(item.getChannelCode());
			response.setSupportBindModes(Collections.emptyList());
		}
		return response;
	}

	/**
	 * 解析绑卡组当前挂起的子单。
	 * 若 currentBindOrderNo 指向的子单已经终态，则顺带清理组上的挂起指针，避免后续流程被脏状态阻塞。
	 */
	private PlatformBindOrderDO resolveCurrentPendingBindOrder(PlatformBindGroupDO group) {
		if (StringUtils.isEmpty(group.getCurrentBindOrderNo())) {
			return null;
		}
		PlatformBindOrderDO bindOrder = bindOrderMapper.selectByBindOrderNo(group.getCurrentBindOrderNo())
				.orElse(null);
		if (bindOrder == null || isFinalBindStatus(bindOrder.getStatus())) {
			group.setCurrentBindOrderNo(null);
			group.setCurrentChannelCode(null);
			if (isBlockingFailedOrder(bindOrder)) {
				group.setStatus(ChannelResult.Status.PROCESSING);
				group.setFailReason(resolveGroupFailReason(bindOrder, bindOrder.getFailReason()));
			} else if (!Objects.equals(ChannelResult.Status.SUCCESS, group.getStatus())
					&& !Objects.equals(ChannelResult.Status.FAILED, group.getStatus())) {
				group.setStatus(ChannelResult.Status.PROCESSING);
			}
			platformBindGroupMapper.updateById(group);
			return null;
		}
		return bindOrder;
	}

	private void validateChannelSequence(PlatformBindGroupDO group,
	                                     List<String> routes,
	                                     String targetChannelCode) {
		// 找出该通道在路由快照中的索引位置
		int targetIndex = routes.indexOf(targetChannelCode);
		if (targetIndex < 0) {
			throw new PaymentException("CHANNEL_NOT_IN_ROUTE",
					"指定通道不在本绑卡组路由中: " + targetChannelCode);
		}

		// 收集所有已路由完成（非阻断型终态）的通道
		List<PlatformBindOrderDO> orders =
				bindOrderMapper.selectByGroupNoOrderByRouteIndex(group.getGroupNo());
		Set<String> completedChannels = orders.stream()
				.filter(this::isRouteCompleted)
				.map(PlatformBindOrderDO::getChannelCode)
				.collect(Collectors.toSet());

		// 顺序约束：目标通道之前的所有通道必须已路由完成，防止跳过前置通道
		for (int i = 0; i < targetIndex; i++) {
			String prior = routes.get(i);
			if (!completedChannels.contains(prior)) {
				throw new PaymentException("CHANNEL_OUT_OF_ORDER",
						"通道顺序不合法，前置通道 [" + prior + "] 尚未完成，无法发起 [" + targetChannelCode + "]");
			}
		}
	}
	/**
	 * 查询绑卡组聚合状态。
	 *
	 * @param groupNo 绑卡组号
	 * @param userId 当前用户
	 * @return 绑卡组结果
	 */
	public BindResult queryBindGroup(String groupNo, Long userId) {
		PlatformBindGroupDO group = platformBindGroupMapper.selectByGroupNo(groupNo)
				.orElseThrow(() -> new PaymentException("GROUP_NOT_FOUND", "绑卡组不存在: " + groupNo));
		if (userId != null && !Objects.equals(userId, group.getUserId())) {
			throw new PaymentException("GROUP_NOT_FOUND", "绑卡组不存在: " + groupNo);
		}

		PlatformBindOrderDO pending = resolveCurrentPendingBindOrder(group);
		if (pending != null) {
			BindResult result = buildResultFromLocalState(pending);
			return fillBankCardInfo(group, fillGroupPosition(group, result, pending));
		}

		List<PlatformBindOrderDO> orders = bindOrderMapper.selectByGroupNoOrderByRouteIndex(groupNo);
		refreshGroupProgress(group);

		Optional<PlatformBindOrderDO> blockingFailedOrder = findBlockingFailedOrder(orders);
		if (blockingFailedOrder.isPresent()) {
			BindResult result = pendingRetry(group, blockingFailedOrder.get(), blockingFailedOrder.get().getFailReason());
			return fillBankCardInfo(group, fillGroupPosition(group, result, blockingFailedOrder.get()));
		}

		if (Objects.equals(ChannelResult.Status.SUCCESS, group.getStatus())
				|| Objects.equals(ChannelResult.Status.FAILED, group.getStatus())) {
			return fillBankCardInfo(group, buildFinalGroupQueryResult(group, orders));
		}

		if (isAllBindChannelsCompleted(group, orders)) {
			return fillBankCardInfo(group, finalizeGroup(group));
		}

		List<String> routes = parseRouteSnapshot(group.getRouteSnapshot());
		int total = routes.isEmpty() ? ObjectUtils.defaultIfNull(group.getTotalChannels(), 0) : routes.size();
		int nextRouteIndex = Math.min(resolveCompletedChannels(orders) + 1, Math.max(total, 1));
		String nextChannelCode = nextRouteIndex > 0 && nextRouteIndex <= routes.size() ? routes.get(nextRouteIndex - 1) : null;
		PlatformBindOrderDO lastOrder = ObjectUtils.isEmpty(orders) ? null : orders.get(orders.size() - 1);
		return fillBankCardInfo(group, BindResult.builder()
				.bindOrderNo(lastOrder == null ? null : lastOrder.getBindOrderNo())
				.groupNo(group.getGroupNo())
				.currentChannelCode(nextChannelCode)
				.status(ChannelResult.Status.PROCESSING)
				.nextAction(BindNextAction.INITIATE_NEXT)
				.message(orders.isEmpty() ? "绑卡组已创建，请发起第一个通道" : "当前通道已结束，请继续下一通道")
				.currentRouteIndex(nextRouteIndex)
				.completedChannels(resolveCompletedChannels(orders))
				.successChannels(ObjectUtils.defaultIfNull(group.getSuccessChannels(), 0))
				.totalChannels(total)
				.bindRoutes(buildBindRoutesFromSnapshot(routes))
				.build());
	}

	/**
	 * 执行解绑。
	 *
	 * @param cmd 解绑命令
	 * @return 解绑结果
	 */
	public UnbindResult unbindCard(UnbindCardCmd cmd) {
		PlatformBindCardDO card;
		if (cmd.getUserId() != null && cmd.getUserCardId() != null) {
			card = userCardMapper.selectByIdAndUserId(cmd.getUserCardId(), cmd.getUserId())
					.orElseThrow(() -> new PaymentException("CARD_NOT_FOUND", "绑卡记录不存在: " + cmd.getUserCardId()));
		} else {
			card = userCardMapper.selectById(cmd.getUserCardId());
		}
		if (ObjectUtils.isEmpty(card)) {
			throw new PaymentException("CARD_NOT_FOUND", "绑卡记录不存在: " + cmd.getUserCardId());
		}
		if (!Objects.equals(CardStatus.ACTIVE, card.getStatus())) {
			throw new PaymentException("CARD_DISABLED", "当前银行卡不是可解绑状态: " + card.getStatus());
		}

		ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(card.getChannelCode());
		if (!ac.capability().isSupportUnbind()) {
			throw new PaymentException("UNBIND_NOT_SUPPORTED", "当前通道不支持解绑银行卡: " + card.getChannelCode());
		}

		long logId = saveLog(card.getBindOrderNo(), OpLogType.BIND_UNBIND, card.getChannelCode(), cmd, cmd.getOperatorUserId());
		BindRequest req = BindRequest.builder()
				.bindOrderNo(card.getBindOrderNo())
				.channelCode(card.getChannelCode())
				.userId(card.getUserId())
				.bankCardNo(resolveFullBankCardNo(card))
				.channelTraceNo(card.getAuthCodeEnc())
				.authCode(card.getAuthCodeEnc())
				.extra(buildUnbindExtra(card))
				.logId(logId)
				.config(ac.getConfig())
				.extra(cmd.getExtra())
				.build();

		ChannelResult channelResult = execute(logId, () -> ac.getAdapter().unbindCard(req));
		if (channelResult.getStatus() == ChannelResult.Status.SUCCESS) {
			int updated = userCardMapper.updateStatusByIdAndUserId(card.getId(), card.getUserId(), "DISABLED");
			log.info("[platform] [BindService] 解绑成功并更新本地卡状态: cardId={}, channel={}, updated={}",
					card.getId(), card.getChannelCode(), updated);
		}
		return UnbindResult.from(card, channelResult);
	}

	/**
	 * 处理回调/补偿后的当前通道收口。
	 * 这里的 currentBindOrderNo/currentChannelCode 只表示“绑卡组当前卡在哪个外部等待点上”。
	 * 如果某个子单已经拿到最终结果（SUCCESS/FAILED），只收口当前子单并返回最新组进度，
	 * 是否进入下一通道由前端显式调用推进接口决定。
	 */
	/**
	 * 在回调或补偿结果落地后，推进绑卡组整体状态。
	 *
	 * @param bindOrderNo 绑卡子单号
	 * @param result 外部返回结果
	 * @return 绑卡组聚合结果
	 */
	@Transactional
	public BindResult settleGroupAfterExternalResult(String bindOrderNo, ChannelResult result) {
		PlatformBindOrderDO bindOrder = bindOrderMapper.selectByBindOrderNo(bindOrderNo)
				.orElseThrow(() -> new PaymentException("ORDER_NOT_FOUND", "绑卡订单不存在: " + bindOrderNo));
		if (StringUtils.isBlank(bindOrder.getGroupNo())) {
			return enrichBindSceneParams(bindOrderNo, BindResult.from(bindOrderNo, result), result);
		}

		PlatformBindGroupDO group = platformBindGroupMapper.selectByGroupNo(bindOrder.getGroupNo())
				.orElseThrow(() -> new PaymentException("GROUP_NOT_FOUND", "绑卡组不存在: " + bindOrder.getGroupNo()));

		if (result.getStatus() == ChannelResult.Status.SUCCESS) {
			persistCard(bindOrder, result, bindOrder.getBindMode());
		}

		if (result.getStatus() == ChannelResult.Status.PROCESSING) {
			refreshGroupProgress(group);
			// 结果仍在进行中：记录当前挂起的子单和通道，前端后续可据此轮询
			group.setCurrentBindOrderNo(bindOrderNo);
			group.setCurrentChannelCode(bindOrder.getChannelCode());
			group.setStatus(result.getStatus());
			group.setFailReason(result.getFailMsg());
			platformBindGroupMapper.updateById(group);
			return buildResult(group, bindOrderNo, result);
		}

		// 已拿到终态结果（SUCCESS/FAILED）：清除挂起状态，等待前端显式推进下一通道
		refreshGroupProgress(group);
		group.setCurrentBindOrderNo(null);
		group.setCurrentChannelCode(null);
		// 若存在阻断型失败子单，需等待用户重试，不能直接终态
		if (isBlockingFailedOrder(bindOrder)) {
			return pendingRetry(group, bindOrder, result.getFailMsg());
		}
		// 所有通道都已完成，尝试终态绑卡组
		if (isAllBindChannelsCompleted(group)) {
			return finalizeGroup(group);
		}
		// 还有未完成通道，保持处理中状态，通知前端进入下一通道
		group.setStatus(ChannelResult.Status.PROCESSING);
		group.setFailReason(result.getStatus() == ChannelResult.Status.FAILED ? result.getFailMsg() : null);
		platformBindGroupMapper.updateById(group);
		return buildAdvanceResult(group, bindOrderNo, result);
	}

	/**
	 * 解析当前发起请求关联的绑卡组。
	 *
	 * @param cmd 发起绑卡命令
	 * @return 绑卡组；独立绑卡场景下可能返回 {@code null}
	 */
	private PlatformBindGroupDO resolveBindGroup(InitiateBindCmd cmd) {
		if (StringUtils.isEmpty(cmd.getGroupNo())) {
			return null;
		}
		PlatformBindGroupDO group = platformBindGroupMapper.selectByGroupNo(cmd.getGroupNo())
				.orElseThrow(() -> new PaymentException("GROUP_NOT_FOUND", "绑卡组不存在: " + cmd.getGroupNo()));
		if (cmd.getUserId() != null && !Objects.equals(cmd.getUserId(), group.getUserId())) {
			throw new PaymentException("GROUP_NOT_FOUND", "绑卡组不存在: " + cmd.getGroupNo());
		}
		return group;
	}

	private String requireChannelCode(String channelCode) {
		if (StringUtils.isBlank(channelCode)) {
			throw new PaymentException("INVALID_PARAM", "绑卡通道不能为空");
		}
		return channelCode.trim();
	}

	private PlatformBindGroupDO buildStandaloneBindContext(InitiateBindCmd cmd, String channelCode) {
		PlatformBindGroupDO group = new PlatformBindGroupDO();
		group.setUserId(cmd.getUserId());
		group.setBankCardNoEnc(cmd.getBankCardNo());
		group.setBankCardNoMask(cmd.getBankCardNo());
		group.setBankName(cmd.getBankName());
		group.setBankBranchName(cmd.getBankBranchName());
		group.setBankShortName(cmd.getBankShortName());
		group.setBankCodeSnapshot(serializeBankCardCodes(cmd.getBankCardCodes()));
		group.setMobile(cmd.getMobile());
		group.setUserName(cmd.getUserName());
		group.setIdCardNoEnc(StringUtils.trimToNull(cmd.getIdCardNo()));
		group.setCardType(cmd.getCardType());
		group.setRouteSnapshot(channelCode);
		group.setTotalChannels(1);
		group.setTriedChannels(0);
		group.setSuccessChannels(0);
		group.setStatus(ChannelResult.Status.PROCESSING);
		return group;
	}

	private void updateGroupSnapshotForBind(PlatformBindGroupDO group, InitiateBindCmd cmd) {
		if (!Objects.equals(group.getBankCardNoEnc(), cmd.getBankCardNo())) {
			throw new PaymentException("CARD_CHANGED", "组流程绑卡禁止更换银行卡号");
		}
		group.setBankName(cmd.getBankName());
		group.setBankBranchName(cmd.getBankBranchName());
		group.setBankShortName(cmd.getBankShortName());
		group.setBankCodeSnapshot(serializeBankCardCodes(cmd.getBankCardCodes()));
		group.setMobile(cmd.getMobile());
		group.setUserName(cmd.getUserName());
		group.setIdCardNoEnc(StringUtils.trimToNull(cmd.getIdCardNo()));
		group.setCardType(cmd.getCardType());
		group.setTotalChannels(parseRouteSnapshot(group.getRouteSnapshot()).size());
		group.setStatus(ChannelResult.Status.PROCESSING);
		group.setFailReason(null);
		platformBindGroupMapper.updateById(group);
	}

	private int resolveRouteIndex(PlatformBindGroupDO group, String channelCode) {
		if (group == null || StringUtils.isBlank(group.getGroupNo())) {
			return 1;
		}
		List<String> routes = parseRouteSnapshot(group.getRouteSnapshot());
		int index = routes.indexOf(channelCode);
		return index < 0 ? bindOrderMapper.selectByGroupNoOrderByRouteIndex(group.getGroupNo()).size() + 1 : index + 1;
	}

	/**
	 * 校验指定通道是否符合绑卡组当前推进顺序。
	 *
	 * @param group 绑卡组
	 * @param channelCode 通道编码
	 */
	private void validateGroupChannelOrder(PlatformBindGroupDO group, String channelCode) {
		List<String> routes = parseRouteSnapshot(group.getRouteSnapshot());
		if (routes.isEmpty()) {
			throw new PaymentException("NO_BIND_ROUTE", "绑卡组缺少规则快照: " + group.getGroupNo());
		}
		List<PlatformBindOrderDO> allOrders = bindOrderMapper.selectByGroupNoOrderByRouteIndex(group.getGroupNo());
		Optional<PlatformBindOrderDO> blockingFailedOrder = findBlockingFailedOrder(allOrders);
		if (blockingFailedOrder.isPresent()) {
			PlatformBindOrderDO failedOrder = blockingFailedOrder.get();
			if (Objects.equals(failedOrder.getChannelCode(), channelCode)) {
				return;
			}
		}
		List<PlatformBindOrderDO> orders = allOrders.stream()
				.filter(this::isRouteCompleted)
				.collect(Collectors.toList());
		if (!orders.isEmpty()) {
			PlatformBindOrderDO lastOrder = orders.get(orders.size() - 1);
			if (Objects.equals(ChannelResult.Status.PROCESSING, lastOrder.getStatus())) {
				throw new PaymentException("GROUP_BLOCKED", "当前通道仍在处理中: " + lastOrder.getChannelCode());
			}
			if (isBlockingFailedOrder(lastOrder) && Objects.equals(lastOrder.getChannelCode(), channelCode)) {
				return;
			}
		}
		int nextIndex = orders.size();
		if (nextIndex >= routes.size()) {
			throw new PaymentException("GROUP_FINISHED", "绑卡组已无可发起通道: " + group.getGroupNo());
		}
		String expectedChannelCode = routes.get(nextIndex);
		if (!Objects.equals(expectedChannelCode, channelCode)) {
			throw new PaymentException("INVALID_BIND_ROUTE",
					"绑卡通道顺序不匹配，期望通道: " + expectedChannelCode + "，实际通道: " + channelCode);
		}
	}

	private PlatformBindOrderDO createBindOrder(PlatformBindGroupDO group, InitiateBindCmd cmd,
	                                            String channelCode, int routeIndex) {
		PlatformBindOrderDO bindOrder = new PlatformBindOrderDO();
		bindOrder.setBindOrderNo(orderNoGen.generateBindOrderNo());
		bindOrder.setUserId(cmd.getUserId());
		bindOrder.setGroupNo(group == null ? null : group.getGroupNo());
		bindOrder.setChannelCode(channelCode);
		bindOrder.setBindMode(cmd.getBindMode());
		bindOrder.setRouteIndex(routeIndex);
		bindOrder.setStatus(ChannelResult.Status.INIT);
		bindOrder.setAction(BindNextAction.POLL);
		bindOrder.setBankCardNoMask(cmd.getBankCardNo());
		bindOrder.setCardType(cmd.getCardType());
		bindOrderMapper.insert(bindOrder);
		return bindOrder;
	}

	/**
	 * 将单通道发起结果转换为面向前端的绑卡结果。
	 *
	 * @param group 绑卡组
	 * @param bindOrder 绑卡子单
	 * @param channelResult 通道结果
	 * @return 绑卡结果
	 */
	private BindResult settleInitiateResult(PlatformBindGroupDO group, PlatformBindOrderDO bindOrder,
	                                        ChannelResult channelResult) {
		if (group == null) {
			return enrichBindResult(null, bindOrder.getBindOrderNo(), channelResult, bindOrder.getBindMode());
		}
		if (StringUtils.isBlank(group.getGroupNo())) {
			return enrichBindResult(null, bindOrder.getBindOrderNo(), channelResult, resolveBindOrderMode(bindOrder.getBindOrderNo()));
		}

		group.setTriedChannels(ObjectUtils.defaultIfNull(group.getTriedChannels(), 0) + 1);
		refreshGroupProgress(group);
		if (channelResult.getStatus() == ChannelResult.Status.PROCESSING) {
			group.setCurrentBindOrderNo(bindOrder.getBindOrderNo());
			group.setCurrentChannelCode(bindOrder.getChannelCode());
			group.setStatus(channelResult.getStatus());
			group.setFailReason(channelResult.getFailMsg());
		} else {
			group.setCurrentBindOrderNo(null);
			group.setCurrentChannelCode(null);
			group.setStatus(resolveRunningGroupStatus(group));
			group.setFailReason(channelResult.getStatus() == ChannelResult.Status.FAILED ? channelResult.getFailMsg() : null);
		}
		platformBindGroupMapper.updateById(group);
		if (channelResult.getStatus() != ChannelResult.Status.PROCESSING) {
			List<PlatformBindOrderDO> orders = bindOrderMapper.selectByGroupNoOrderByRouteIndex(group.getGroupNo());
			Optional<PlatformBindOrderDO> blockingFailedOrder = findBlockingFailedOrder(orders);
			if (blockingFailedOrder.isPresent()) {
				return pendingRetry(group, blockingFailedOrder.get(), blockingFailedOrder.get().getFailReason());
			}
			if (isAllBindChannelsCompleted(group, orders)) {
				return finalizeGroup(group);
			}
			return buildAdvanceResult(group, bindOrder.getBindOrderNo(), channelResult);
		}
		return buildResult(group, bindOrder.getBindOrderNo(), channelResult);
	}

	private ChannelResult.Status resolveRunningGroupStatus(PlatformBindGroupDO group) {
		return ChannelResult.Status.PROCESSING;
	}

	/**
	 * 调用通道发起绑卡。
	 * 请求参数统一从绑卡组快照和当前子单中组装，确保后续查询、回调、补偿使用同一份上下文。
	 */
	private ChannelResult initiateSingleChannel(PlatformBindGroupDO group, PlatformBindOrderDO bindOrder,
	                                            InitiateBindCmd cmd, ResolvedBankSupport bankSupport) {
		long logId = saveLog(bindOrder.getBindOrderNo(), OpLogType.BIND_INIT, bindOrder.getChannelCode(), group, cmd.getOperatorUserId());
		ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(bindOrder.getChannelCode());
		String notifyUrl = StringUtils.defaultIfBlank(
				cmd.getNotifyUrl(),
				ac.getConfig().getBindCallbackUrl() + ac.getConfig().getChannelCode()
		);

		BindRequest req = BindRequest.builder()
				.bindOrderNo(bindOrder.getBindOrderNo())
				.channelCode(bindOrder.getChannelCode())
				.bindMode(bindOrder.getBindMode())
				.bankCardNo(group.getBankCardNoEnc())
				.bankName(group.getBankName())
				.bankBranchName(group.getBankBranchName())
				.bankShortName(group.getBankShortName())
				.bankCnaps(bankSupport.getBankCode())
				.userId(bindOrder.getUserId())
				.mobile(group.getMobile())
				.userName(group.getUserName())
				.idCardNo(decryptNullable(group.getIdCardNoEnc()))
				.notifyUrl(notifyUrl)
				.returnUrl(cmd.getReturnUrl())
				.clientIp(cmd.getClientIp())
				.config(ac.getConfig())
				.extra(cmd.getExtra())
				.logId(logId)
				.build();
		return execute(logId, () -> ac.getAdapter().initiateBind(req));
	}

	private ResolvedBankSupport resolveBankSupport(PlatformBindGroupDO group, PlatformBindOrderDO bindOrder) {
		try {
			return platformBankCardSupportService.resolve(VerifyBindCmd.builder()
					.channelCode(bindOrder.getChannelCode())
					.bankCardNo(group.getBankCardNoEnc())
					.bankName(group.getBankName())
					.bankBranchName(group.getBankBranchName())
					.bankShortName(group.getBankShortName())
					.build());
		} catch (PaymentException ex) {
			if (!Objects.equals("BANK_CARD_UNSUPPORTED", ex.getErrorCode())) {
				throw ex;
			}
			return ResolvedBankSupport.builder()
					.supported(false)
					.bankName(group.getBankName())
					.source("UNSUPPORTED")
					.build();
		}
	}

	private boolean isBindModeSupported(PlatformBindOrderDO bindOrder) {
		BindMode bindMode = bindOrder.getBindMode();
		if (bindMode == null) {
			return false;
		}
		ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(bindOrder.getChannelCode());
		return ac.capability().supportsBindMode(bindMode);
	}

	private String buildUnsupportedBindModeReason(PlatformBindOrderDO bindOrder) {
		return "当前通道不支持绑卡模式: " + bindOrder.getChannelCode() + "/" + bindOrder.getBindMode();
	}

	private String buildUnsupportedReason(PlatformBindOrderDO bindOrder, ResolvedBankSupport bankSupport) {
		String bankName = bankSupport == null ? null : StringUtils.firstNonBlank(bankSupport.getBankName(), bankSupport.getBankShortName());
		if (StringUtils.isNotBlank(bankName)) {
			return "当前通道不支持该银行卡: " + bankName;
		}
		return "当前通道不支持该银行卡: " + bindOrder.getChannelCode();
	}

	/**
	 * 在绑卡成功后持久化绑卡记录。
	 *
	 * @param bindOrder 绑卡子单
	 * @param result 通道结果
	 * @param bindMode 绑卡模式
	 */
	private void persistCard(PlatformBindOrderDO bindOrder, ChannelResult result, BindMode bindMode) {
		PlatformBindGroupDO group = StringUtils.isBlank(bindOrder.getGroupNo())
				? null
				: platformBindGroupMapper.selectByGroupNo(bindOrder.getGroupNo()).orElse(null);
		persistCard(bindOrder, result, bindMode, group, null);
	}

	/**
	 * 在绑卡成功后持久化绑卡记录，并按解析结果补齐银行卡信息。
	 * insertIgnore 用于抵御回调、主动查询、补偿并发收口时的重复落库。
	 */
	private void persistCard(PlatformBindOrderDO bindOrder, ChannelResult result, BindMode bindMode,
	                         PlatformBindGroupDO group, ResolvedBankSupport bankSupport) {
		// bankSupport 优先使用调用方直接传入的解析结果，否则重新从组和通道解析
		ResolvedBankSupport resolvedBankSupport = bankSupport != null ? bankSupport : resolvePersistedBankSupport(bindOrder, group);
		PlatformBindCardDO card = new PlatformBindCardDO();
		card.setUserId(bindOrder.getUserId());
		card.setBindGroupNo(bindOrder.getGroupNo());
		card.setChannelCode(bindOrder.getChannelCode());
		card.setBindOrderNo(bindOrder.getBindOrderNo());
		// authCode 即通道侧的绑卡协议号，后续代扣时作为签约凭证使用
		card.setAuthCodeEnc(result.getAuthCode());
		card.setBankCardNoMask(bindOrder.getBankCardNoMask());
		card.setUserName(group == null ? null : group.getUserName());
		card.setMobile(group == null ? null : group.getMobile());
		// bankName 优先取组快照，兜底取解析结果
		card.setBankName(StringUtils.firstNonBlank(group == null ? null : group.getBankName(),
				resolvedBankSupport == null ? null : resolvedBankSupport.getBankName()));
		card.setBankBranchName(StringUtils.firstNonBlank(group == null ? null : group.getBankBranchName(),
				resolvedBankSupport == null ? null : resolvedBankSupport.getBankBranchName()));
		card.setBankCode(resolvedBankSupport == null ? null : resolvedBankSupport.getBankCode());
		card.setBankCardCode(resolvedBankSupport == null ? null : resolvedBankSupport.getBankCardCode());
		card.setBankCardCnaps(resolvedBankSupport == null ? null : resolvedBankSupport.getBankCardCnaps());
		card.setCardType(bindOrder.getCardType());
		card.setPayTypeLabel(resolvePayTypeLabel(bindMode));
		card.setStatus(CardStatus.ACTIVE);
		card.setBoundAt(LocalDateTime.now());
		// insertIgnore 抵御回调、主动查询、补偿并发收口时的重复落库
		int inserted = userCardMapper.insertIgnore(card);
		if (inserted <= 0) {
			// 幂等：已存在时不重复写入
			log.info("[platform] [BindService] 绑卡单已存在，跳过重复插入: userId={}, channel={}, bindOrderNo={}",
					bindOrder.getUserId(), bindOrder.getChannelCode(), bindOrder.getBindOrderNo());
			return;
		}

		log.info("[platform] [BindService] 绑卡记录已持久化: groupNo={}, userId={}, channel={}, cardId={}",
				bindOrder.getGroupNo(), card.getUserId(), card.getChannelCode(), card.getId());
	}

	private ResolvedBankSupport resolvePersistedBankSupport(PlatformBindOrderDO bindOrder, PlatformBindGroupDO group) {
		if (group == null) {
			return null;
		}
		try {
			return resolveBankSupport(group, bindOrder);
		} catch (RuntimeException ex) {
			log.warn("[platform] [BindService] 解析绑卡落库银行信息失败: bindOrderNo={}, channel={}, msg={}",
					bindOrder.getBindOrderNo(), bindOrder.getChannelCode(), ex.getMessage());
			return null;
		}
	}

	/**
	 * 计算绑卡组终态并输出聚合结果。
	 * 只要存在阻断型失败则返回待重试；全部通道完成且至少一个成功时，组置为成功并发送成功通知。
	 *
	 * @param group 绑卡组
	 * @return 绑卡组结果
	 */
	private BindResult finalizeGroup(PlatformBindGroupDO group) {
		refreshGroupProgress(group);
		List<PlatformBindOrderDO> orders = bindOrderMapper.selectByGroupNoOrderByRouteIndex(group.getGroupNo());
		Optional<PlatformBindOrderDO> blockingFailedOrder = findBlockingFailedOrder(orders);
		if (blockingFailedOrder.isPresent()) {
			return failGroup(group, blockingFailedOrder.get(), blockingFailedOrder.get().getFailReason());
		}
		boolean hasSuccess = orders.stream().anyMatch(item -> Objects.equals(ChannelResult.Status.SUCCESS, item.getStatus()));
		// hasPending：仅当子单处于需要外部动作的处理中才算挂起。
		// INIT 表示子单刚创建未发起，不应阻塞组终态判断；SUCCESS/FAILED 为终态。
		boolean hasPending = orders.stream().anyMatch(item -> isWaitingExternalAction(item.getStatus()));

		if (hasPending) {
			// 存在真正挂起的子单（如等待短信确认或跳转回调），组不能终态，继续等待
			group.setStatus(ChannelResult.Status.PROCESSING);
			platformBindGroupMapper.updateById(group);
			String pendingOrderNo = orders.stream()
					.filter(o -> isWaitingExternalAction(o.getStatus()))
					.map(PlatformBindOrderDO::getBindOrderNo)
					.findFirst().orElse(group.getCurrentBindOrderNo());
			return buildResult(group, pendingOrderNo,
					ChannelResult.pending(group.getCurrentChannelCode(), pendingOrderNo, null, null));
		}

		// 所有通道均已完成且无挂起，但无一成功 → 整组失败
		if (!hasSuccess) {
			group.setStatus(ChannelResult.Status.FAILED);
			if (StringUtils.isBlank(group.getFailReason())) {
				group.setFailReason("当前绑卡组所有成员均未成功");
			}
			group.setCurrentBindOrderNo(null);
			group.setCurrentChannelCode(null);
			platformBindGroupMapper.updateById(group);
			return BindResult.builder()
					.groupNo(group.getGroupNo())
					.status(ChannelResult.Status.FAILED)
					.nextAction(BindNextAction.DONE)
					.message(group.getFailReason())
					.completedChannels(resolveCompletedChannels(orders))
					.successChannels(0)
					.totalChannels(ObjectUtils.defaultIfNull(group.getTotalChannels(), 0))
					.build();
		}

		// 至少一个通道成功 → 计算组终态并持久化
		group.setStatus(resolveFinalGroupStatus(orders));
		group.setFailReason(null);
		group.setCurrentBindOrderNo(null);
		group.setCurrentChannelCode(null);
		platformBindGroupMapper.updateById(group);
		if (Objects.equals(ChannelResult.Status.SUCCESS, group.getStatus())) {
			// 组成功后：作废换绑来源组的旧绑卡记录，并发布成功通知
			invalidateChangedGroupsAfterSuccess(group);
			publishBindGroupSuccess(group, orders);
		}
		PlatformBindOrderDO lastOrder = orders.isEmpty() ? null : orders.get(orders.size() - 1);
		return BindResult.builder()
				.bindOrderNo(lastOrder == null ? null : lastOrder.getBindOrderNo())
				.groupNo(group.getGroupNo())
				.status(ChannelResult.Status.SUCCESS)
				.nextAction(BindNextAction.DONE)
				.message("绑卡组执行完成")
				.completedChannels(resolveCompletedChannels(orders))
				.successChannels(ObjectUtils.defaultIfNull(group.getSuccessChannels(), 0))
				.totalChannels(ObjectUtils.defaultIfNull(group.getTotalChannels(), 0))
				.build();
	}

	private BindCardSnapshot resolveBindCardSnapshot(PlatformBindOrderDO bindOrder) {
		if (bindOrder == null) {
			return null;
		}
		PlatformBindCardDO bindCard = userCardMapper.selectLatestByBindOrderNoAndStatus(bindOrder.getBindOrderNo(), CardStatus.ACTIVE.name())
				.orElseGet(() -> StringUtils.isBlank(bindOrder.getGroupNo())
						? null
						: userCardMapper.selectLatestByBindGroupNoAndStatus(bindOrder.getGroupNo(), CardStatus.ACTIVE.name()).orElse(null));
		return buildBindCardSnapshot(bindCard);
	}

	private void publishBindGroupSuccess(PlatformBindGroupDO group, List<PlatformBindOrderDO> orders) {
		PlatformBindOrderDO lastSuccessOrder = orders.stream()
				.filter(order -> Objects.equals(ChannelResult.Status.SUCCESS, order.getStatus()))
				.reduce((first, second) -> second)
				.orElse(null);
		platformResultNotificationService.publishBindGroupSuccessAfterCommit(
				group.getGroupNo(),
				lastSuccessOrder == null ? group.getCurrentChannelCode() : lastSuccessOrder.getChannelCode(),
				lastSuccessOrder == null ? null : lastSuccessOrder.getChannelTraceNo());
	}

	private boolean isChangeGroup(PlatformBindGroupDO group) {
		return group != null && StringUtils.isNotBlank(group.getChangeGroupNo());
	}

	private void invalidateChangedGroupsAfterSuccess(PlatformBindGroupDO newGroup) {
		if (!isChangeGroup(newGroup)) {
			return;
		}
		PlatformBindGroupDO oldGroups = platformBindGroupMapper.selectReplaceableGroups(newGroup.getUserId(), newGroup.getChangeGroupNo());
		if (oldGroups == null) {
			return;
		}

		String failReason = "换绑作废，新绑卡组: " + newGroup.getGroupNo();
		int disabledCards = userCardMapper.disableActiveByBindGroupNos(oldGroups.getGroupNo());
		int invalidGroups = platformBindGroupMapper.invalidateByGroupNos(Collections.singletonList(oldGroups.getGroupNo()), failReason);
		log.info("[platform] [BindService] 新绑卡组成功，已作废旧绑卡组合: newGroupNo={}, oldGroupNos={}, invalidGroups={}, disabledCards={}",
				newGroup.getGroupNo(), oldGroups.getGroupNo(), invalidGroups, disabledCards);
	}

	/**
	 * 判断子单是否处于"等待外部动作"的中间态，即挂起状态。
	 * 不包含 INIT（刚创建未发起）和终态（SUCCESS/FAILED）。
	 */
	private boolean isWaitingExternalAction(ChannelResult.Status status) {
		return Objects.equals(ChannelResult.Status.PROCESSING, status);
	}

	/**
	 * 刷新组维度的统计字段。
	 * triedChannels/successChannels 属于派生状态，每次以子单事实状态重新计算，避免组表累计值漂移。
	 */
	private void refreshGroupProgress(PlatformBindGroupDO group) {
		List<PlatformBindOrderDO> orders = bindOrderMapper.selectByGroupNoOrderByRouteIndex(group.getGroupNo());
		int successCount = 0;
		for (PlatformBindOrderDO order : orders) {
			if (Objects.equals(ChannelResult.Status.SUCCESS, order.getStatus())) {
				successCount++;
			}
		}
		// triedChannels 取子单总数和当前记录值的较大值，防止异常场景下数值回退
		group.setTriedChannels(Math.max(ObjectUtils.defaultIfNull(group.getTriedChannels(), 0), orders.size()));
		// successChannels 每次以子单事实状态重新计算，避免累计值漂移
		group.setSuccessChannels(successCount);
		// totalChannels 为空时从路由快照解析（兜底保障，正常情况下创建组时已赋值）
		if (group.getTotalChannels() == null) {
			group.setTotalChannels(parseRouteSnapshot(group.getRouteSnapshot()).size());
		}
	}

	private boolean isAllBindChannelsCompleted(PlatformBindGroupDO group) {
		return isAllBindChannelsCompleted(group, bindOrderMapper.selectByGroupNoOrderByRouteIndex(group.getGroupNo()));
	}

	private boolean isAllBindChannelsCompleted(PlatformBindGroupDO group, List<PlatformBindOrderDO> orders) {
		int total = resolveTotalChannels(group);
		return total > 0 && resolveCompletedChannels(orders) >= total;
	}

	private int resolveTotalChannels(PlatformBindGroupDO group) {
		if (group == null) {
			return 0;
		}
		List<String> routes = parseRouteSnapshot(group.getRouteSnapshot());
		return routes.isEmpty() ? ObjectUtils.defaultIfNull(group.getTotalChannels(), 0) : routes.size();
	}

	private List<String> parseRouteSnapshot(String routeSnapshot) {
		if (StringUtils.isBlank(routeSnapshot)) {
			return Collections.emptyList();
		}
		return Arrays.stream(routeSnapshot.split(","))
				.filter(StringUtils::isNotBlank)
				.collect(Collectors.toList());
	}

	private BindResult fillBankCardInfo(PlatformBindGroupDO group, BindResult bindResult) {
		if (group == null || bindResult == null) {
			return bindResult;
		}
		Map<String, String> bankCardCodes = parseBankCardCodes(group.getBankCodeSnapshot());
		String channelCode = StringUtils.firstNonBlank(bindResult.getCurrentChannelCode(), group.getCurrentChannelCode(),
				firstRouteCode(group.getRouteSnapshot()));
		String bankCode = StringUtils.firstNonBlank(bankCardCodes.get(channelCode), firstBankCode(bankCardCodes));
		PlatformChannelSupportedBankDO bankMapping = resolveBankMapping(channelCode, bankCode, group.getBankName());
		if (bankMapping != null) {
			bankCode = StringUtils.firstNonBlank(bankCode, bankMapping.getBankCode());
		}
		bindResult.setBankCardInfo(BindBankCardInfo.builder()
				.bankCardNoMask(group.getBankCardNoMask())
				.bankName(group.getBankName())
				.bankShortName(group.getBankShortName())
				.bankCnaps(bankCode)
				.bankCardCodes(bankCardCodes)
				.userName(group.getUserName())
				.mobile(group.getMobile())
				.cardType(group.getCardType())
				.build());
		return bindResult;
	}

	private Map<String, String> parseBankCardCodes(String bankCodeSnapshot) {
		Map<String, String> result = new LinkedHashMap<>();
		if (StringUtils.isBlank(bankCodeSnapshot)) {
			return result;
		}
		try {
			JSONObject jsonObject = JSON.parseObject(bankCodeSnapshot);
			if (jsonObject != null) {
				jsonObject.forEach((channelCode, bankCode) -> {
					if (StringUtils.isNotBlank(channelCode) && bankCode != null && StringUtils.isNotBlank(String.valueOf(bankCode))) {
						result.put(channelCode, String.valueOf(bankCode));
					}
				});
			}
		} catch (Exception ex) {
			log.warn("[platform] [BindService] 解析 bankCodeSnapshot 失败: {}", ex.getMessage());
		}
		return result;
	}

	private String firstRouteCode(String routeSnapshot) {
		List<String> routes = parseRouteSnapshot(routeSnapshot);
		return routes.isEmpty() ? null : routes.get(0);
	}

	private String firstBankCode(Map<String, String> bankCardCodes) {
		if (ObjectUtils.isEmpty(bankCardCodes)) {
			return null;
		}
		return bankCardCodes.values().stream().filter(StringUtils::isNotBlank).findFirst().orElse(null);
	}

	private PlatformChannelSupportedBankDO resolveBankMapping(String channelCode, String bankCode, String bankName) {
		if (StringUtils.isBlank(channelCode)) {
			return null;
		}
		if (StringUtils.isNotBlank(bankCode)) {
			Optional<PlatformChannelSupportedBankDO> bankMapping =
					platformChannelSupportedBankMapper.selectByChannelCodeAndBankCode(channelCode, bankCode);
			if (bankMapping.isPresent()) {
				return bankMapping.get();
			}
		}
		if (StringUtils.isNotBlank(bankName)) {
			return platformChannelSupportedBankMapper.selectSupportedMatch(channelCode, bankName, null).orElse(null);
		}
		return null;
	}

	private String decryptNullable(String ciphertext) {
		return StringUtils.trimToNull(ciphertext);
	}

	private String serializeBankCardCodes(Map<String, String> bankCardCodes) {
		if (ObjectUtils.isEmpty(bankCardCodes)) {
			return null;
		}
		Map<String, String> normalized = new LinkedHashMap<String, String>();
		bankCardCodes.forEach((channelCode, bankCode) -> {
			if (StringUtils.isNoneBlank(channelCode, bankCode)) {
				normalized.put(channelCode.trim(), bankCode.trim());
			}
		});
		return ObjectUtils.isEmpty(normalized) ? null : JSON.toJSONString(normalized);
	}


	private String resolvePayTypeLabel(BindMode bindMode) {
		switch (bindMode) {
			case SMS_VERIFY:
				return "短信验证绑卡";
			case REDIRECT_H5:
				return "跳转H5绑卡";
			case OAUTH_WECHAT:
			case OAUTH_ALIPAY:
				return "授权绑卡";
			default:
				return "无需绑卡";
		}
	}

	private String resolveFullBankCardNo(PlatformBindCardDO card) {
		if (card == null || StringUtils.isBlank(card.getBindGroupNo())) {
			return card == null ? null : card.getBankCardNoMask();
		}
		return platformBindGroupMapper.selectByGroupNo(card.getBindGroupNo())
				.map(group -> decryptNullable(group.getBankCardNoEnc()))
				.orElse(card.getBankCardNoMask());
	}

	private Map<String, String> buildUnbindExtra(PlatformBindCardDO card) {
		Map<String, String> extra = new LinkedHashMap<>();
		if (card == null) {
			return extra;
		}
		if (StringUtils.isNotBlank(card.getAuthCodeEnc())) {
			extra.put("authCode", card.getAuthCodeEnc());
			extra.put("signNo", card.getAuthCodeEnc());
			extra.put("treatyId", card.getAuthCodeEnc());
		}
		String fullBankCardNo = resolveFullBankCardNo(card);
		if (StringUtils.isNotBlank(fullBankCardNo)) {
			extra.put("bankCardNo", fullBankCardNo);
		}
		if (StringUtils.isNotBlank(card.getBankCardNoMask())) {
			extra.put("bankCardNoMask", card.getBankCardNoMask());
		}
		return extra;
	}

	private boolean isFinalBindStatus(ChannelResult.Status status) {
		return Objects.equals(ChannelResult.Status.SUCCESS, status)
				|| Objects.equals(ChannelResult.Status.FAILED, status);
	}

	private BindResult buildResultFromLocalState(PlatformBindOrderDO bindOrder) {
		if (Objects.equals(ChannelResult.Status.SUCCESS, bindOrder.getStatus())) {
			return enrichBindResult(bindOrder.getGroupNo(), bindOrder.getBindOrderNo(),
					BindResult.fromStored(bindOrder.getBindOrderNo(), bindOrder.getChannelCode(), bindOrder.getStatus(),
							resolveStoredAction(bindOrder), null, bindOrder.getFailReason()));
		}
		if (Objects.equals(ChannelResult.Status.FAILED, bindOrder.getStatus())
				|| Objects.equals(ChannelResult.Status.PROCESSING, bindOrder.getStatus())) {
			BindNextAction action = resolveStoredAction(bindOrder);
			return enrichBindResult(bindOrder.getGroupNo(), bindOrder.getBindOrderNo(),
					BindResult.fromStored(bindOrder.getBindOrderNo(), bindOrder.getChannelCode(), bindOrder.getStatus(),
							action, null, bindOrder.getFailReason()));
		}
		BindMode bindMode = bindOrder.getBindMode();
		ChannelResult result = ChannelResult.processing(bindOrder.getChannelCode(), bindOrder.getBindOrderNo(), bindOrder.getChannelTraceNo(),
				ChannelResult.Action.ADVANCE, null);
		return enrichBindResult(bindOrder.getGroupNo(), bindOrder.getBindOrderNo(), result, bindMode);
	}

	private BindNextAction resolveStoredAction(PlatformBindOrderDO bindOrder) {
		if (bindOrder == null) {
			return BindNextAction.POLL;
		}
		if (StringUtils.isNotBlank(bindOrder.getGroupNo())) {
			Optional<PlatformBindGroupDO> group = platformBindGroupMapper.selectByGroupNo(bindOrder.getGroupNo());
			if (group.isPresent() && isFinalBindStatus(group.get().getStatus())) {
				return BindNextAction.DONE;
			}
		}
		if (bindOrder.getAction() != null) {
			return bindOrder.getAction();
		}
		if (Objects.equals(ChannelResult.Status.PROCESSING, bindOrder.getStatus())) {
			return BindNextAction.POLL;
		}
		if (Objects.equals(ChannelResult.Status.FAILED, bindOrder.getStatus())) {
			return BindNextAction.INITIATE_RETRY;
		}
		return BindNextAction.DONE;
	}

	private BindResult enrichBindResult(String groupNo, String bindOrderNo, ChannelResult result) {
		return enrichBindResult(groupNo, bindOrderNo, result, null);
	}

	private BindResult enrichBindResult(String groupNo, String bindOrderNo, BindResult bindResult) {
		BindResult enrichedResult = enrichBindSceneParams(bindOrderNo, bindResult, null);
		if (StringUtils.isBlank(groupNo)) {
			return enrichedResult;
		}
		return platformBindGroupMapper.selectByGroupNo(groupNo)
				.map(group -> fillGroupProgress(group, enrichedResult))
				.orElse(enrichedResult);
	}

	private BindResult enrichBindResult(String groupNo, String bindOrderNo, ChannelResult result, BindMode bindMode) {
		if (StringUtils.isBlank(groupNo)) {
			return enrichBindSceneParams(bindOrderNo, BindResult.from(bindOrderNo, result, bindMode), result);
		}
		return platformBindGroupMapper.selectByGroupNo(groupNo)
				.map(group -> buildResult(group, bindOrderNo, result))
				.orElseGet(() -> enrichBindSceneParams(bindOrderNo, BindResult.from(bindOrderNo, result, bindMode), result));
	}

	private BindResult fillGroupProgress(PlatformBindGroupDO group, BindResult bindResult) {
		bindResult.setGroupNo(group.getGroupNo());
		bindResult.setCurrentChannelCode(group.getCurrentChannelCode());
		bindResult.setCompletedChannels(resolveCompletedChannels(bindOrderMapper.selectByGroupNoOrderByRouteIndex(group.getGroupNo())));
		bindResult.setSuccessChannels(ObjectUtils.defaultIfNull(group.getSuccessChannels(), 0));
		bindResult.setTotalChannels(ObjectUtils.defaultIfNull(group.getTotalChannels(), 0));
		bindResult.setBindRoutes(buildBindRoutesFromSnapshot(parseRouteSnapshot(group.getRouteSnapshot())));
		return bindResult;
	}

	private BindResult fillGroupPosition(PlatformBindGroupDO group, BindResult bindResult, PlatformBindOrderDO bindOrder) {
		if (bindResult == null) {
			return null;
		}
		List<String> routes = parseRouteSnapshot(group.getRouteSnapshot());
		Integer routeIndex = resolveRouteIndex(bindOrder, routes);
		bindResult.setCurrentRouteIndex(routeIndex);
		if (StringUtils.isBlank(bindResult.getCurrentChannelCode()) && bindOrder != null) {
			bindResult.setCurrentChannelCode(bindOrder.getChannelCode());
		}
		bindResult.setBindRoutes(buildBindRoutesFromSnapshot(routes));
		return bindResult;
	}

	private Integer resolveRouteIndex(PlatformBindOrderDO bindOrder, List<String> routes) {
		if (bindOrder == null) {
			return null;
		}
		if (bindOrder.getRouteIndex() != null && bindOrder.getRouteIndex() > 0) {
			return bindOrder.getRouteIndex();
		}
		if (StringUtils.isNotBlank(bindOrder.getChannelCode())) {
			int index = routes.indexOf(bindOrder.getChannelCode());
			if (index >= 0) {
				return index + 1;
			}
		}
		return null;
	}

	private BindResult buildFinalGroupQueryResult(PlatformBindGroupDO group, List<PlatformBindOrderDO> orders) {
		PlatformBindOrderDO lastOrder = ObjectUtils.isEmpty(orders) ? null : orders.get(orders.size() - 1);
		List<String> routes = parseRouteSnapshot(group.getRouteSnapshot());
		int total = routes.isEmpty() ? ObjectUtils.defaultIfNull(group.getTotalChannels(), 0) : routes.size();
		Integer currentRouteIndex = lastOrder == null ? (total == 0 ? null : total) : resolveRouteIndex(lastOrder, routes);
		String currentChannelCode = lastOrder == null ? group.getCurrentChannelCode() : lastOrder.getChannelCode();
		ChannelResult.Status status = group.getStatus();
		String message = Objects.equals(ChannelResult.Status.SUCCESS, status)
				? "绑卡组执行完成"
				: StringUtils.firstNonBlank(group.getFailReason(), "绑卡组执行失败");
		return BindResult.builder()
				.bindOrderNo(lastOrder == null ? null : lastOrder.getBindOrderNo())
				.groupNo(group.getGroupNo())
				.currentChannelCode(currentChannelCode)
				.status(status)
				.nextAction(BindNextAction.DONE)
				.message(message)
				.currentRouteIndex(currentRouteIndex)
				.completedChannels(resolveCompletedChannels(orders))
				.successChannels(ObjectUtils.defaultIfNull(group.getSuccessChannels(), 0))
				.totalChannels(total)
				.bindRoutes(buildBindRoutesFromSnapshot(routes))
				.build();
	}

	private List<BindRouteConfigResponse> buildBindRoutesFromSnapshot(List<String> routes) {
		if (ObjectUtils.isEmpty(routes)) {
			return Collections.emptyList();
		}
		List<BindRouteConfigResponse> responses = new ArrayList<>();
		for (int i = 0; i < routes.size(); i++) {
			String channelCode = routes.get(i);
			BindRouteConfigResponse response = new BindRouteConfigResponse();
			response.setChannelCode(channelCode);
			response.setChannelName(channelCode);
			response.setEnabled(true);
			response.setSort(i + 1);
			response.setSupportBindModes(Collections.emptyList());
			try {
				ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(channelCode);
				if (ac.getConfig() != null) {
					response.setChannelName(StringUtils.firstNonBlank(ac.getConfig().getChannelName(), channelCode));
					response.setSupportBindModes(ac.getConfig().getBindModes() == null
							? Collections.emptyList()
							: new ArrayList<>(ac.getConfig().getBindModes()));
				}
			} catch (Exception ex) {
				response.setSupportBindModes(Collections.emptyList());
			}
			responses.add(response);
		}
		return responses;
	}

	private BindResult buildResult(PlatformBindGroupDO group, String bindOrderNo, ChannelResult result) {
		BindResult bindResult = BindResult.from(bindOrderNo, result, resolveBindOrderMode(bindOrderNo));
		bindResult = enrichBindSceneParams(bindOrderNo, bindResult, result);
		return fillGroupPosition(group, fillGroupProgress(group, bindResult),
				StringUtils.isBlank(bindOrderNo) ? null : bindOrderMapper.selectByBindOrderNo(bindOrderNo).orElse(null));
	}

	private BindMode resolveBindOrderMode(String bindOrderNo) {
		if (StringUtils.isNotBlank(bindOrderNo)) {
			Optional<PlatformBindOrderDO> bindOrder = bindOrderMapper.selectByBindOrderNo(bindOrderNo);
			if (bindOrder.isPresent()) {
				BindMode bindMode = bindOrder.get().getBindMode();
				if (bindMode != null) {
					return bindMode;
				}
			}
		}
		return null;
	}

	/**
	 * 为绑卡结果补齐前端场景信息。
	 * 主要处理跳转地址和 nextAction 的对齐，让前端在 PROCESSING 场景下能拿到准确的下一步动作。
	 *
	 * @param bindOrderNo 绑卡子单号
	 * @param bindResult 已构造结果
	 * @param channelResult 通道结果
	 * @return 补齐场景后的绑卡结果
	 */
	private BindResult enrichBindSceneParams(String bindOrderNo, BindResult bindResult, ChannelResult channelResult) {
		if (bindResult == null || StringUtils.isBlank(bindOrderNo) || bindResult.getStatus() != ChannelResult.Status.PROCESSING) {
			return bindResult;
		}
		PlatformBindOrderDO bindOrder = bindOrderMapper.selectByBindOrderNo(bindOrderNo).orElse(null);
		if (StringUtils.isBlank(bindResult.getRedirectUrl()) && channelResult != null && StringUtils.isNotBlank(channelResult.getRedirectUrl())) {
			bindResult.setRedirectUrl(channelResult.getRedirectUrl());
		}
		if (StringUtils.isNotBlank(bindResult.getRedirectUrl())) {
			return alignBindSceneAction(bindResult, bindOrder);
		}
		String redirectUrl = channelResult == null ? null : extractBindRedirectUrl(toJsonString(channelResult.getRawResponse()));
		if (StringUtils.isNotBlank(redirectUrl)) {
			bindResult.setRedirectUrl(redirectUrl);
			return alignBindSceneAction(bindResult, bindOrder);
		}
		if (bindOrder != null && StringUtils.isNotBlank(bindOrder.getRedirectUrl())) {
			bindResult.setRedirectUrl(bindOrder.getRedirectUrl());
			return alignBindSceneAction(bindResult, bindOrder);
		}
		redirectUrl = loadBindRedirectUrlFromInitLog(bindOrderNo);
		if (StringUtils.isNotBlank(redirectUrl)) {
			bindResult.setRedirectUrl(redirectUrl);
		}
		return alignBindSceneAction(bindResult, bindOrder);
	}

	private BindResult alignBindSceneAction(BindResult bindResult, PlatformBindOrderDO bindOrder) {
		if (bindResult == null || bindOrder == null || isBindSceneAction(bindResult.getNextAction())
				|| !isBindSceneAction(bindOrder.getAction()) || StringUtils.isBlank(bindResult.getRedirectUrl())) {
			return bindResult;
		}
		bindResult.setNextAction(bindOrder.getAction());
		bindResult.setMessage(resolveBindSceneMessage(bindOrder.getAction()));
		return bindResult;
	}

	private boolean isBindSceneAction(BindNextAction action) {
		return action == BindNextAction.REDIRECT
				|| action == BindNextAction.OAUTH;
	}

	private String resolveBindSceneMessage(BindNextAction action) {
		if (action == BindNextAction.REDIRECT) {
			return "请跳转至三方页面完成绑卡";
		}
		return "请跳转至三方页面完成授权";
	}

	private String loadBindRedirectUrlFromInitLog(String bindOrderNo) {
		List<PlatformOpLogDO> logs = platformOpLogMapper.selectByBizNo(bindOrderNo);
		if (ObjectUtils.isEmpty(logs)) {
			return null;
		}
		for (int i = logs.size() - 1; i >= 0; i--) {
			PlatformOpLogDO opLog = logs.get(i);
			if (opLog == null || opLog.getOpType() != OpLogType.BIND_INIT) {
				continue;
			}
			String redirectUrl = extractBindRedirectUrl(opLog.getChannelResponse());
			if (StringUtils.isNotBlank(redirectUrl)) {
				return redirectUrl;
			}
		}
		return null;
	}

	private String extractBindRedirectUrl(String channelResponse) {
		if (StringUtils.isBlank(channelResponse)) {
			return null;
		}
		try {
			Object parsed = JSON.parse(channelResponse);
			if (parsed instanceof String) {
				return StringUtils.trimToNull((String) parsed);
			}
			if (parsed instanceof JSONObject) {
				return findStringValue((JSONObject) parsed, 0,
						"redirectUrl", "redirect_url", "url", "bindUrl", "bind_url",
						"authUrl", "auth_url", "signUrl", "sign_url", "cashierUrl", "cashier_url");
			}
		} catch (Exception e) {
			return channelResponse.trim();
		}
		return null;
	}

	private String toJsonString(Object value) {
		if (value == null) {
			return null;
		}
		if (value instanceof String) {
			return (String) value;
		}
		return JSON.toJSONString(value);
	}

	private String findStringValue(JSONObject json, int depth, String... keys) {
		String value = findJsonValue(json, depth, keys);
		return StringUtils.trimToNull(value);
	}

	private String findJsonValue(Object node, int depth, String... keys) {
		if (node == null || depth > 3) {
			return null;
		}
		if (node instanceof JSONObject) {
			JSONObject json = (JSONObject) node;
			for (String key : keys) {
				Object value = json.get(key);
				if (value instanceof String && StringUtils.isNotBlank((String) value)) {
					return (String) value;
				}
				if (value != null && !(value instanceof JSONObject) && !(value instanceof JSONArray)) {
					return JSON.toJSONString(value);
				}
			}
			for (Object value : json.values()) {
				String found = findJsonValue(value, depth + 1, keys);
				if (StringUtils.isNotBlank(found)) {
					return found;
				}
			}
			return null;
		}
		if (node instanceof JSONArray) {
			for (Object value : (JSONArray) node) {
				String found = findJsonValue(value, depth + 1, keys);
				if (StringUtils.isNotBlank(found)) {
					return found;
				}
			}
		}
		return null;
	}

	private BindResult buildAdvanceResult(PlatformBindGroupDO group, String bindOrderNo, ChannelResult latestResult) {
		String message = "当前通道已结束，请继续下一通道";
		if (latestResult != null && latestResult.getStatus() == ChannelResult.Status.FAILED && StringUtils.isNotBlank(latestResult.getFailMsg())) {
			message = latestResult.getFailMsg();
		}
		List<PlatformBindOrderDO> orders = bindOrderMapper.selectByGroupNoOrderByRouteIndex(group.getGroupNo());
		List<String> routes = parseRouteSnapshot(group.getRouteSnapshot());
		int total = routes.isEmpty() ? ObjectUtils.defaultIfNull(group.getTotalChannels(), 0) : routes.size();
		int nextRouteIndex = Math.min(resolveCompletedChannels(orders) + 1, Math.max(total, 1));
		String nextChannelCode = nextRouteIndex > 0 && nextRouteIndex <= routes.size() ? routes.get(nextRouteIndex - 1) : null;
		BindResult bindResult = BindResult.builder()
				.bindOrderNo(bindOrderNo)
				.groupNo(group.getGroupNo())
				.status(ChannelResult.Status.PROCESSING)
				.nextAction(BindNextAction.INITIATE_NEXT)
				.currentChannelCode(nextChannelCode)
				.message(message)
				.currentRouteIndex(nextRouteIndex)
				.completedChannels(resolveCompletedChannels(orders))
				.successChannels(ObjectUtils.defaultIfNull(group.getSuccessChannels(), 0))
				.totalChannels(total)
				.bindRoutes(buildBindRoutesFromSnapshot(routes))
				.build();
		return bindResult;
	}

	private int resolveCompletedChannels(List<PlatformBindOrderDO> orders) {
		int completed = 0;
		for (PlatformBindOrderDO order : orders) {
			if (isFinalBindStatus(order.getStatus())) {
				completed++;
			}
		}
		return completed;
	}

	private ChannelResult.Status resolveFinalGroupStatus(List<PlatformBindOrderDO> orders) {
		if (findBlockingFailedOrder(orders).isPresent()) {
			return ChannelResult.Status.FAILED;
		}
		boolean hasSuccess = false;
		boolean hasNonSuccess = false;
		for (PlatformBindOrderDO order : orders) {
			if (Objects.equals(ChannelResult.Status.SUCCESS, order.getStatus())) {
				hasSuccess = true;
			} else if (isFinalBindStatus(order.getStatus())) {
				hasNonSuccess = true;
			}
		}
		if (hasSuccess && hasNonSuccess) {
			return ChannelResult.Status.SUCCESS;
		}
		return hasSuccess ? ChannelResult.Status.SUCCESS : ChannelResult.Status.FAILED;
	}

	private Optional<PlatformBindOrderDO> findBlockingFailedOrder(List<PlatformBindOrderDO> orders) {
		if (ObjectUtils.isEmpty(orders)) {
			return Optional.empty();
		}
		return orders.stream()
				.filter(this::isBlockingFailedOrder)
				.findFirst();
	}

	private boolean isBlockingFailedOrder(PlatformBindOrderDO order) {
		return order != null
				&& Objects.equals(ChannelResult.Status.FAILED, order.getStatus())
				&& !Objects.equals(BindNextAction.INITIATE_NEXT, order.getAction())
				&& !Objects.equals(BindNextAction.SKIPPED, order.getAction());
	}

	private boolean isRouteCompleted(PlatformBindOrderDO order) {
		return order != null
				&& isFinalBindStatus(order.getStatus())
				&& !isBlockingFailedOrder(order);
	}

	private BindResult failGroup(PlatformBindGroupDO group, PlatformBindOrderDO bindOrder, String failReason) {
		String resolvedFailReason = resolveGroupFailReason(bindOrder, failReason);
		group.setStatus(ChannelResult.Status.FAILED);
		group.setFailReason(resolvedFailReason);
		group.setCurrentBindOrderNo(null);
		group.setCurrentChannelCode(null);
		platformBindGroupMapper.updateById(group);
		return BindResult.builder()
				.bindOrderNo(bindOrder == null ? null : bindOrder.getBindOrderNo())
				.groupNo(group.getGroupNo())
				.status(ChannelResult.Status.FAILED)
				.nextAction(BindNextAction.DONE)
				.message(resolvedFailReason)
				.completedChannels(resolveCompletedChannels(bindOrderMapper.selectByGroupNoOrderByRouteIndex(group.getGroupNo())))
				.successChannels(ObjectUtils.defaultIfNull(group.getSuccessChannels(), 0))
				.totalChannels(ObjectUtils.defaultIfNull(group.getTotalChannels(), 0))
				.build();
	}

	private BindResult pendingRetry(PlatformBindGroupDO group, PlatformBindOrderDO bindOrder, String failReason) {
		String resolvedFailReason = resolveGroupFailReason(bindOrder, failReason);
		group.setStatus(ChannelResult.Status.PROCESSING);
		group.setCurrentBindOrderNo(bindOrder.getBindOrderNo());
		group.setCurrentChannelCode(bindOrder.getChannelCode());
		group.setFailReason(resolvedFailReason);
		platformBindGroupMapper.updateById(group);
		log.info("[platform] [BindService] 通道失败等待用户重试: groupNo={}, bindOrderNo={}, reason={}",
				group.getGroupNo(), bindOrder.getBindOrderNo(), resolvedFailReason);
		return BindResult.builder()
				.bindOrderNo(bindOrder.getBindOrderNo())
				.groupNo(group.getGroupNo())
				.currentChannelCode(bindOrder.getChannelCode())
				.status(ChannelResult.Status.PROCESSING)
				.nextAction(BindNextAction.INITIATE_RETRY)
				.message(resolvedFailReason)
				.currentRouteIndex(resolveRouteIndex(bindOrder, parseRouteSnapshot(group.getRouteSnapshot())))
				.completedChannels(resolveCompletedChannels(bindOrderMapper.selectByGroupNoOrderByRouteIndex(group.getGroupNo())))
				.successChannels(ObjectUtils.defaultIfNull(group.getSuccessChannels(), 0))
				.totalChannels(ObjectUtils.defaultIfNull(group.getTotalChannels(), 0))
				.bindRoutes(buildBindRoutesFromSnapshot(parseRouteSnapshot(group.getRouteSnapshot())))
				.build();
	}

	private String resolveGroupFailReason(PlatformBindOrderDO bindOrder, String failReason) {
		if (StringUtils.isNotBlank(failReason)) {
			return failReason;
		}
		if (bindOrder != null && StringUtils.isNotBlank(bindOrder.getFailReason())) {
			return bindOrder.getFailReason();
		}
		return "绑卡组存在失败通道，流程终止";
	}
}
