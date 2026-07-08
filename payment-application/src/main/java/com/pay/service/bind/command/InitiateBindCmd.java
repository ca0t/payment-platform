package com.pay.service.bind.command;

import com.pay.domain.enums.mode.BindMode;

import java.util.Map;

@lombok.Data
@lombok.Builder
/**
 * 发起绑卡命令，作为绑卡服务的统一输入模型。
 */
public class InitiateBindCmd {
	/**
	 * 用户 ID
	 */
	private Long userId;
	/**
	 * 组内绑卡时传入，表示本次发起所属的绑卡组。
	 * 为空时退化为单次独立绑卡（后端自建单通道组）。
	 */
	private String groupNo;
	/**
	 * 指定通道编码
	 */
	private String channelCode;
	/**
	 * 绑卡模式
	 */
	private BindMode bindMode;
	/**
	 * 银行卡号明文
	 */
	private String bankCardNo;
	/**
	 * 开户名
	 */
	private String bankName;
	/**
	 * 支行名称
	 */
	private String bankBranchName;
	/**
	 * 银行联行号
	 */
	private String bankCnaps;
	private String bankShortName;
	/**
	 * 银行预留手机号
	 */
	private String mobile;
	/**
	 * 持卡人姓名
	 */
	private String userName;
	/**
	 * 身份证号
	 */
	private String idCardNo;
	/**
	 * 路由绑卡时的通道银行编码映射，key=channelCode，value=bankCode
	 */
	private Map<String, String> bankCardCodes;
	//回调地址
	private String notifyUrl;
	private String returnUrl;
	/**
	 * 卡类型，默认借记卡
	 */
	@lombok.Builder.Default
	private String cardType = "DEBIT";
	/**
	 * 宿主侧传入的操作人 ID
	 */
	private String operatorUserId;
	private String clientIp;
	//额外参数
	private final Map<String, String> extra;
}
