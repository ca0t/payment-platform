package com.pay.service.result;

import com.pay.channel.ChannelResult;
import com.pay.domain.enums.type.OpType;
import com.pay.service.compensation.PlatformCompensationService;
import com.pay.service.session.PlatformSessionAccumulateService;
import com.pay.service.process.PlatformProcessResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 状态机结果副作用执行器。
 *
 * <p>执行顺序：
 * <ul>
 *   <li>状态变化后按需注册补偿任务。</li>
 *   <li>状态变化后按需累计账单已付金额。</li>
 *   <li>终态结果统一收口补偿任务。</li>
 *   <li>非绑卡结果在事务提交后通知业务监听器。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformResultSideEffectService {

	private final PlatformCompensationService platformCompensationService;
	private final PlatformSessionAccumulateService platformSessionAccumulateService;
	private final PlatformResultNotificationService platformResultNotificationService;

	/**
	 * 应用状态机推进后的副作用。
	 *
	 * @param platformProcessResult 状态机处理结果
	 * @param result 通道标准结果
	 */
	public void apply(PlatformProcessResult platformProcessResult, ChannelResult result) {
		if (platformProcessResult == null || result == null) {
			return;
		}

		log.info("[platform] [应用能力] apply 开始: bizNo={}, opType={}, resultStatus={}, stateChanged={}, isFinalState={}",
				platformProcessResult.getBizNo(), platformProcessResult.getOpType(),
				result.getStatus(), platformProcessResult.isStateChanged(), result.isFinalState());

		if (platformProcessResult.isStateChanged()) {
			// 状态变化时：按需注册补偿任务（仅处理中状态需要，由状态机通过 registerCompensation 标记）
			if (platformProcessResult.isRegisterCompensation()) {
				platformCompensationService.register(platformProcessResult.getBizNo(), result.getChannelCode(),
						result.getChannelTraceNo(), platformProcessResult.getOpType());
			}

			// 支付成功/退款成功时累计账单已付金额（amountDelta 非空表示需要累计）
			if (platformProcessResult.getBizBillNo() != null && platformProcessResult.getAmountDelta() != null) {
				platformSessionAccumulateService.accumulate(platformProcessResult.getBizBillNo(), platformProcessResult.getAmountDelta());
			}
		}

		if (result.isFinalState()) {
			// 终态时收口所有补偿任务，无论状态是否变化（防止重复补偿）
			log.info("[platform] [应用能力] 终态，准备收口补偿任务: bizNo={}, opType={}", platformProcessResult.getBizNo(), platformProcessResult.getOpType());
			platformCompensationService.markCompensationDone(platformProcessResult.getBizNo(),
					platformProcessResult.getOpType());
			log.info("[platform] [应用能力] 收口补偿任务完成: bizNo={}, opType={}", platformProcessResult.getBizNo(), platformProcessResult.getOpType());
		}

		// 绑卡通知由 PlatformBindService 在组整体终态后统一发出，此处跳过，避免子单级别的重复通知
		if (!Objects.equals(OpType.BIND, platformProcessResult.getOpType())) {
			if (!platformProcessResult.isStateChanged()) {
				// 状态未变化（如重复回调）：不发通知，避免上游收到重复事件
				log.info("[platform] [应用能力] 状态未变化，跳过业务结果通知: bizNo={}, opType={}, resultStatus={}",
						platformProcessResult.getBizNo(), platformProcessResult.getOpType(), result.getStatus());
				return;
			}
			log.info("[platform] [应用能力] 准备发送结果通知: bizNo={}, opType={}, resultStatus={}", platformProcessResult.getBizNo(), platformProcessResult.getOpType(), result.getStatus());
			// 在事务提交后发出通知，确保上游读到的是已提交的最新状态
			platformResultNotificationService.publishAfterCommit(platformProcessResult, result);
		}
	}
}
