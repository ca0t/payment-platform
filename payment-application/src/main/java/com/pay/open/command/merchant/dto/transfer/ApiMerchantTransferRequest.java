package com.pay.open.command.merchant.dto.transfer;

import com.pay.open.command.merchant.dto.ApiMerchantBaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ApiMerchantTransferRequest extends ApiMerchantBaseRequest {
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
