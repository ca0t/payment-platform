package com.pay.open.command.merchant.dto.recharge;


import com.pay.open.command.merchant.dto.ApiMerchantBaseRequest;
import lombok.*;

/**
 * MerchantInfo
 *
 * @author wangyi.
 * @date 2026/5/12 09:31
 */

@Data
@EqualsAndHashCode(callSuper = true)
public class ApiMerchantQueryRechargeRequest extends ApiMerchantBaseRequest {
	private String requestNo;
}
