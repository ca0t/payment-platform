package com.pay.open.command.merchant.dto.info;

import com.pay.open.command.merchant.dto.ApiMerchantBaseRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ApiMerchantQueryInfoRequest extends ApiMerchantBaseRequest {
	private String requestNo;
}
