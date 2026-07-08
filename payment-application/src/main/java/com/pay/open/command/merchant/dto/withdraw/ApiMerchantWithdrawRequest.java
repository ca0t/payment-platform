package com.pay.open.command.merchant.dto.withdraw;

import com.pay.open.command.merchant.dto.ApiMerchantBaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ApiMerchantWithdrawRequest extends ApiMerchantBaseRequest {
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
