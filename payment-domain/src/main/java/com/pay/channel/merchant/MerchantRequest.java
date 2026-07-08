package com.pay.channel.merchant;


import com.pay.channel.merchant.request.MerchantRechargeRequest;
import com.pay.channel.merchant.request.MerchantRegisterRequest;
import com.pay.channel.merchant.request.MerchantTransferRequest;
import com.pay.channel.merchant.request.MerchantWithdrawRequest;
import com.pay.config.PlatformChannelConfig;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.SuperBuilder;
import lombok.ToString;

import java.util.Map;

/**
 * AccountBalanceRequest
 *
 * @author wangyi.
 * @date 2026/5/11 19:11
 */

@Getter
@Builder(toBuilder = true)
@ToString
public class MerchantRequest {
	/**
	 * 请求ID
	 */
	private String requestId;
	/**
	 * 通道编码
	 */
	private String channelCode;
	/**
	 * 日志ID
	 */
	private Long logId;
	/**
	 * 请求ip
	 */
	private String clientIp;
	/**
	 * 通道配置
	 */
	private PlatformChannelConfig config;
	/**
	 * 扩展参数
	 */
	private Map<String, String> extra;
	/**
	 * 充值请求
	 */
	private MerchantRechargeRequest rechargeRequest;
	/**
	 * 转账请求
	 */
	private MerchantTransferRequest transferRequest;
	/**
	 * 提现请求
	 */
	private MerchantWithdrawRequest withdrawRequest;
	/**
	 * 注册请求
	 */
	private MerchantRegisterRequest registerRequest;
}
