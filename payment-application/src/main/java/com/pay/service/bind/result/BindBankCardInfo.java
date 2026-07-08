package com.pay.service.bind.result;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

/**
 * 绑卡组银行卡信息。
 */
@Data
@Builder
public class BindBankCardInfo {
	/**
	 * 脱敏银行卡号
	 */
	private String bankCardNoMask;
	/**
	 * 银行名称
	 */
	private String bankName;
	/**
	 * 银行简称
	 */
	private String bankShortName;
	/**
	 * 银行编码
	 */
	private String bankCnaps;
	/**
	 * 各通道银行编码。
	 */
	private Map<String, String> bankCardCodes;
	/**
	 * 持卡人姓名
	 */
	private String userName;
	/**
	 * 银行预留手机号
	 */
	private String mobile;
	/**
	 * 卡类型
	 */
	private String cardType;
}
