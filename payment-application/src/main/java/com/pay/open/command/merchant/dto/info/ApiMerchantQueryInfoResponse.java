package com.pay.open.command.merchant.dto.info;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * MerchantInfo
 *
 * @author wangyi.
 * @date 2026/5/12 09:31
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiMerchantQueryInfoResponse {
	private String merchantId;
	private String merchantName;
	private String token;
	/**
	 * 原始报文存档
	 */
	private Object rawResponse;
}
