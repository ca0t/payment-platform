package com.pay.channel.merchant.request;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * MerchantTransferRequest
 *
 * @author wangyi.
 * @date 2026/5/12 11:24
 */


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantTransferRequest {
	private String requestNo;
	private Long amount;
	private String targetMerchantId;
	private String targetAccountNo;
	private String targetAccountName;
	private String bankCardNo;
	private String bankName;
	private String bankCode;
	private String bankCnaps;
	private String mobile;
	private String idCardNo;
	private String remark;
}
