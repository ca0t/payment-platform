package com.pay.open.command.result;

import com.pay.open.command.result.dto.ApiCompensationResultNotification;

/**
 * 补偿查询结果监听器。
 * <p>
 * 宿主项目实现该接口并注册为 Spring Bean 后，补偿查询结果被状态机消费、
 * 补偿任务状态更新成功后会收到通知。
 */
public interface CompensationResultListener {

	/**
	 * 补偿查询结果通知。
	 *
	 * @param notification 补偿任务与本次通道查询结果
	 */
	void onCompensationResult(ApiCompensationResultNotification notification);
}
