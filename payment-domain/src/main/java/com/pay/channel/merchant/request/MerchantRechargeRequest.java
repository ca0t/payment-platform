package com.pay.channel.merchant.request;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * MerchantRechargeRequest
 *
 * @author wangyi.
 * @date 2026/5/12 11:24
 */


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantRechargeRequest {
	private String requestNo;
	private Long amount;
	private String accountNo;
	private String accountName;
	private String bankCardNo;
	private String bankName;
	private String bankCode;
	private String bankCnaps;
	private String remark;
}
