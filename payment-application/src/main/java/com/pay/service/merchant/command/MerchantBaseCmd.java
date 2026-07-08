package com.pay.service.merchant.command;

import lombok.Data;

import java.util.Map;

/**
 * 商户能力调用的基础命令参数。
 */
@Data
public class MerchantBaseCmd {
	private String channelCode;
	private String operatorUserId;
	private String clientIp;
	private Map<String, String> extra;
}
