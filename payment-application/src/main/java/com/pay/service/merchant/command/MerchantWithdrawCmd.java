package com.pay.service.merchant.command;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商户提现命令。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MerchantWithdrawCmd extends MerchantBaseCmd {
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
