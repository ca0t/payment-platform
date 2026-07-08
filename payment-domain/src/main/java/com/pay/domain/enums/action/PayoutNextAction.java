package com.pay.domain.enums.action;


/**
 * RefundNextAction
 *
 * @author wangyi.
 * @date 2026/4/10 15:38
 */


public enum PayoutNextAction {
	/** 无需额外动作，流程已结束。 */
	NONE,
	/** 等待异步回调或轮询查询。 */
	POLL
	;
}
