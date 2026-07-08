package com.pay.open.command.support.dto.response;


import lombok.Data;

/**
 * ApiQueryBankSupportResponse
 *
 * @author wangyi.
 * @date 2026/6/27 09:23
 */

@Data
public class ApiQueryBankSupportResponse {
	/**
	 * 是否支持该银行卡
	 */
	private boolean supported;
	/**
	 * 银行编码
	 */
	private String bankCode;
	/**
	 * 银行名称
	 */
	private String bankName;
	/**
	 * 支行名称
	 */
	private String bankBranchName;
	/**
	 * 银行卡编码
	 */
	private String bankCardCode;
	/**
	 * 银联号
	 */
	private String bankCardCnaps;
	/**
	 * 银行简称
	 */
	private String bankShortName;
	/**
	 * 结果来源，例如 CARD_BIN、MANUAL、DEFAULT
	 */
	private String source;
	/**
	 * 原始报文存档
	 */
	private Object rawResponse;
}
