package com.pay.channel.merchant.result;


import lombok.Builder;
import lombok.Data;

/**
 * MerchantInfo
 *
 * @author wangyi.
 * @date 2026/5/12 09:31
 */

@Data
@Builder
public class MerchantInfoResult {
	private final String merchantId;
	private final String merchantName;
	private final String token;
	/**
	 * 原始报文存档
	 */
	private final Object rawResponse;
}
