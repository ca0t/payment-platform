package com.pay.idempotent;


import org.apache.commons.lang3.StringUtils;

/**
 * IdempotentKeyGenerator
 *
 * @author wangyi.
 * @date 2026/6/10 11:42
 */


public class IdempotentKeyGenerator {

	/**
	 * 幂等 key 前缀，与退款、绑卡等其他业务场景区分
	 */
	private static final String IDEMPOTENT_PAYMENT_PREFIX = "pay:";
	/**
	 * 代付幂等键前缀。
	 */
	private static final String IDEMPOTENT_PAYOUT_PREFIX = "payout:";


	/**
	 * 构造幂等 key：优先用 bizPayNo，回退到 bizBillNo（来自支付流水 DO）。
	 * 供 confirmPay / closePayByBusiness / queryPay 清除标记时使用。
	 */
	public static String buildPayIdempotentKey(String bizPayNo, String bizBillNo) {
		if (StringUtils.isNotBlank(bizPayNo)) {
			return IDEMPOTENT_PAYMENT_PREFIX + bizPayNo.trim();
		}
		if (StringUtils.isNotBlank(bizBillNo)) {
			return IDEMPOTENT_PAYMENT_PREFIX + bizBillNo.trim();
		}
		return null;
	}

	/**
	 * 根据代付订单构造代付幂等键。
	 */
	public static String buildPayoutIdempotentKey(String bindOrderNo) {
		if (StringUtils.isNotBlank(bindOrderNo)) {
			return IDEMPOTENT_PAYOUT_PREFIX + bindOrderNo.trim();
		}
		return null;
	}
}
