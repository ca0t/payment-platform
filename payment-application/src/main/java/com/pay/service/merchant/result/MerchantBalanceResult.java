package com.pay.service.merchant.result;


import java.util.Map;

/**
 * AccountBalanceCmd
 *
 * @author wangyi.
 * @date 2026/5/11 19:03
 */


@lombok.Data
@lombok.Builder
public class MerchantBalanceResult {
	/**
	 * 原始报文存档
	 */
	private Object rawResponse;
	/**
	 * 拓展参数
	 */
	private Map<String, String> extResponse;
}
