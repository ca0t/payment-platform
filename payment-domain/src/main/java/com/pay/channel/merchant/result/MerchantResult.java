package com.pay.channel.merchant.result;


import lombok.Builder;
import lombok.Data;

/**
 * MerchantInfo
 *
 * @author wangyi.
 * @date 2026/5/12 09:31
 */

@Data
@Builder
public class MerchantResult {
	/**
	 * 基础信息
	 * 商户号、名称、简称、商户类型、主体类型、营业执照、法人信息
	 */
	private MerchantInfoResult info;

	/**
	 * 账户信息
	 * 余额、结算账户、提现账户、保证金账户、授信额度...
	 */
	private MerchantBalanceResult balance;
}
