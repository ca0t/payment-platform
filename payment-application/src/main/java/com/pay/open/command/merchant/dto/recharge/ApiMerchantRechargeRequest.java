package com.pay.open.command.merchant.dto.recharge;

import com.pay.open.command.merchant.dto.ApiMerchantBaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ApiMerchantRechargeRequest extends ApiMerchantBaseRequest {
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
