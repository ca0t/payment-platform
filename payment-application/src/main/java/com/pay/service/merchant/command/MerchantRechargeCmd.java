package com.pay.service.merchant.command;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商户充值命令。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MerchantRechargeCmd extends MerchantBaseCmd {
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
