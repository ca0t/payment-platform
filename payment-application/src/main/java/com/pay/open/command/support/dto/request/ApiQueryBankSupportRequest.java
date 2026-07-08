package com.pay.open.command.support.dto.request;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ApiQueryBankSupportRequest
 *
 * @author wangyi.
 * @date 2026/6/27 09:23
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ApiQueryBankSupportRequest {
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
