package com.pay.service.bind.command;

@lombok.Data
@lombok.Builder
/**
 * 银行卡支持解析结果，表示通道侧或本地配置解析出的银行信息。
 */
public class ResolvedBankSupport {
	/**
	 * 是否支持该银行卡
	 */
	private final boolean supported;
	/**
	 * 银行编码
	 */
	private final String bankCode;
	/**
	 * 银行名称
	 */
	private final String bankName;
	/**
	 * 支行名称
	 */
	private final String bankBranchName;
	/**
	 * 银行卡编码
	 */
	private final String bankCardCode;
	/**
	 * 银联号
	 */
	private final String bankCardCnaps;
	/**
	 * 银行简称
	 */
	private final String bankShortName;
	/**
	 * 结果来源，例如 CARD_BIN、MANUAL、DEFAULT
	 */
	private final String source;
	/**
	 * 原始报文存档
	 */
	private final Object rawResponse;
}
