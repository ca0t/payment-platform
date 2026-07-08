package com.pay.open.command.result;

import com.pay.open.command.result.dto.ApiPlatformResultNotification;

/**
 * 交易结果监听器。
 * <p>
 * 宿主项目实现该接口并注册为 Spring Bean 后，绑卡、支付、代付、退款
 * 的成功、失败、处理中结果完成状态机处理后会收到通知。
 * 为保证结果入箱的重试语义，默认要求同步执行；如宿主需要异步，
 * 请在实现类方法上自行声明异步并承担对应的可靠性语义。
 */
public interface PlatformResultListener {

	/**
	 * 交易结果通知。
	 *
	 * @param notification 本次交易结果
	 */
	void onResult(ApiPlatformResultNotification notification);
}
