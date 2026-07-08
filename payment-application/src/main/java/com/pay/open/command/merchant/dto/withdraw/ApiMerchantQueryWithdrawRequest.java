package com.pay.open.command.merchant.dto.withdraw;

import com.pay.open.command.merchant.dto.ApiMerchantBaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ApiMerchantQueryWithdrawRequest extends ApiMerchantBaseRequest {
	private String requestNo;
}
