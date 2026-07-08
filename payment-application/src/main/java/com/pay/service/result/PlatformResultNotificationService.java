package com.pay.service.result;

import com.pay.open.command.result.PlatformResultListener;
import com.pay.open.command.result.dto.ApiPlatformResultNotification;
import com.pay.channel.ChannelResult;
import com.pay.domain.enums.type.OpType;
import com.pay.service.process.PlatformProcessResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 交易结果通知服务。
 *
 * <p>职责：
 * <ul>
 *   <li>将支付、退款、代付、绑卡组成功等事件封装为统一通知模型。</li>
 *   <li>优先在事务提交后通知监听器，避免业务读取到未提交状态。</li>
 *   <li>监听器异常只记录日志，不反向影响主交易流程。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformResultNotificationService {

	private final List<PlatformResultListener> platformResultListeners;

	/**
	 * 在事务提交后通知业务结果。
	 *
	 * @param processResult 状态机处理结果
	 * @param result 通道标准结果
	 */
	public void publishAfterCommit(PlatformProcessResult processResult, ChannelResult result) {
		// 无监听器、关键字段为空或状态未变化时跳过通知
		if (processResult == null || result == null || ObjectUtils.isEmpty(platformResultListeners)) {
			return;
		}
		if (StringUtils.isBlank(processResult.getBizNo()) || processResult.getOpType() == null) {
			return;
		}
		if (!processResult.isStateChanged()) {
			log.info("[platform] [结果通知] 状态未变化，忽略通知: bizNo={}, opType={}, resultStatus={}",
					processResult.getBizNo(), processResult.getOpType(), result.getStatus());
			return;
		}

		// 构造统一通知模型，供所有监听器消费
		ApiPlatformResultNotification notification = ApiPlatformResultNotification.builder()
				.bizNo(processResult.getBizNo())
				.opType(processResult.getOpType())
				.channelCode(result.getChannelCode())
				.channelTraceNo(result.getChannelTraceNo())
				.resultStatus(result.getStatus())
				.action(result.getAction())
				.failCode(result.getFailCode())
				.failMsg(result.getFailMsg())
				.rawResponse(result.getRawResponse())
				.stateChanged(processResult.isStateChanged())
				.notifiedAt(LocalDateTime.now())
				.build();

		if (!TransactionSynchronizationManager.isSynchronizationActive()
				|| !TransactionSynchronizationManager.isActualTransactionActive()) {
			log.info("[platform] [结果通知] 无事务，直接通知: bizNo={}, opType={}, resultStatus={}, stateChanged={}",
					notification.getBizNo(), notification.getOpType(), notification.getResultStatus(), notification.getResultStatus());
			notifyListeners(notification);
			return;
		}
		log.info("[platform] [结果通知] 注册 afterCommit 通知: bizNo={}, opType={}, resultStatus={}, stateChanged={}",
				notification.getBizNo(), notification.getOpType(), notification.getResultStatus(), notification.getResultStatus());
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				notifyListeners(notification);
			}
		});
	}

	/**
	 * 在绑卡组整体成功后发送一次聚合成功通知。
	 *
	 * @param groupNo 绑卡组号
	 * @param channelCode 最终成功通道
	 * @param channelTraceNo 最终成功流水号
	 */
	public void publishBindGroupSuccessAfterCommit(String groupNo, String channelCode, String channelTraceNo) {
		if (StringUtils.isBlank(groupNo) || ObjectUtils.isEmpty(platformResultListeners)) {
			return;
		}
		ApiPlatformResultNotification notification = ApiPlatformResultNotification.builder()
				.bizNo(groupNo)
				.opType(OpType.BIND)
				.channelCode(channelCode)
				.channelTraceNo(channelTraceNo)
				.resultStatus(ChannelResult.Status.SUCCESS)
				.action(ChannelResult.Action.NONE)
				.stateChanged(true)
				.notifiedAt(LocalDateTime.now())
				.build();
		publishAfterCommit(notification);
	}

	/**
	 * 直接基于通知对象注册 afterCommit 回调。
	 *
	 * @param notification 统一结果通知
	 */
	private void publishAfterCommit(ApiPlatformResultNotification notification) {
		if (!TransactionSynchronizationManager.isSynchronizationActive()
				|| !TransactionSynchronizationManager.isActualTransactionActive()) {
			log.info("[platform] [结果通知] 无事务，直接通知: bizNo={}, opType={}, resultStatus={}, stateChanged={}",
					notification.getBizNo(), notification.getOpType(), notification.getResultStatus(), notification.getResultStatus());
			notifyListeners(notification);
			return;
		}
		log.info("[platform] [结果通知] 注册 afterCommit 通知: bizNo={}, opType={}, resultStatus={}, stateChanged={}",
				notification.getBizNo(), notification.getOpType(), notification.getResultStatus(), notification.getResultStatus());
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				notifyListeners(notification);
			}
		});
	}

	/**
	 * 顺序通知所有监听器。
	 *
	 * @param notification 统一结果通知
	 */
	private void notifyListeners(ApiPlatformResultNotification notification) {
		log.info("[platform] [结果通知] 开始通知监听器: listenerCount={}, bizNo={}, opType={}, resultStatus={}, stateChanged={}",
				platformResultListeners.size(), notification.getBizNo(), notification.getOpType(),
				notification.getResultStatus(), notification.getResultStatus());
		for (PlatformResultListener listener : platformResultListeners) {
			try {
				listener.onResult(notification);
				log.info("[platform] [结果通知] 监听器执行成功: listener={}, bizNo={}, resultStatus={}",
						listener.getClass().getName(), notification.getBizNo(), notification.getResultStatus());
			} catch (Exception e) {
				log.error("[platform] [结果通知] 交易结果监听器执行失败: listener={}, opType={}, bizNo={}, status={}, error={}",
						listener.getClass().getName(), notification.getOpType(), notification.getBizNo(),
						notification.getResultStatus(), e.getMessage(), e);
			}
		}
	}
}
