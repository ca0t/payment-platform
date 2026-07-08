package com.pay.service.bind.result;

@lombok.Data
@lombok.Builder
/**
 * 银行卡支持校验命令，作为服务层解析银行卡支持情况的输入。
 */
public class VerifyBindCmd {
	/**
	 * 通道编码
	 */
	private String channelCode;
	/**
	 * 银行卡号明文
	 */
	private String bankCardNo;
	/**
	 * 银行名称
	 */
	private String bankName;
	/**
	 * 支行名称
	 */
	private String bankBranchName;
	/**
	 * 银行简称
	 */
	private String bankShortName;
}