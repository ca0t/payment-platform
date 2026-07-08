package com.pay.channel.merchant.request;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * MerchantWithdrawRequest
 *
 * @author wangyi.
 * @date 2026/5/12 11:25
 */


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantWithdrawRequest {
	private String requestNo;
	private Long amount;
	private String bankCardNo;
	private String bankName;
	private String bankCode;
	private String bankCnaps;
	private String accountName;
	private String mobile;
	private String idCardNo;
	private String remark;
}
