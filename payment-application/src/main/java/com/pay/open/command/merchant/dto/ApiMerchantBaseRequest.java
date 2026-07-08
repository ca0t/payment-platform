package com.pay.open.command.merchant.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiMerchantBaseRequest {
	private String channelCode;
	private String operatorUserId;
	private String clientIp;
	private Map<String, String> extra;
}
