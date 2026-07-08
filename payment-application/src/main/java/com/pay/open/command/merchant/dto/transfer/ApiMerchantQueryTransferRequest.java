package com.pay.open.command.merchant.dto.transfer;

import com.pay.open.command.merchant.dto.ApiMerchantBaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ApiMerchantQueryTransferRequest extends ApiMerchantBaseRequest {
	private String requestNo;
}
