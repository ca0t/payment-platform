package com.pay.open.command.merchant.dto.balance;

import com.pay.open.command.merchant.dto.ApiMerchantBaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ApiMerchantQueryBalanceRequest extends ApiMerchantBaseRequest {
	private String requestNo;
}
