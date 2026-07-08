package com.pay.service.merchant.command;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商户间转账命令。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MerchantTransferCmd extends MerchantBaseCmd {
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
