package com.pay.service.pay.command;

import com.pay.domain.enums.mode.PayMode;
import com.pay.domain.enums.mode.PaySource;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.util.Map;

@lombok.Data
@lombok.Builder
/**
 * 发起支付命令，作为支付服务的统一输入。
 */
public class InitiatePayCmd {
	/**
	 * 宿主侧本次支付动作的唯一号（部分付款场景下每笔不同）
	 */
	private String bizPayNo;
	/**
	 * 业务订单号
	 */
	private String bizOrderNo;
	/**
	 * 业务账单号
	 */
	private String bizBillNo;
	/**
	 * 账单总金额（分）
	 */
	private Long totalBillAmount;
	/**
	 * 本次支付金额（分）
	 */
	@NotNull
	@Min(1)
	private Long amount;
	/**
	 * 通道编码
	 */
	private String channelCode;
	/**
	 * 支付方式
	 */
	private PayMode payMode;
	/**
	 * 支付发起来源
	 */
	private PaySource paySource;
	/**
	 * 账单类型
	 */
	private String billType;
	/**
	 * 用户卡 ID
	 */
	private Long userCardId;
	/**
	 * 用户 ID
	 */
	private Long userId;
	/**
	 * 异步通知地址
	 */
	private String notifyUrl;
	/**
	 * 订单标题
	 */
	private String subject;
	/**
	 * 是否在微信环境内
	 */
	private boolean wechatEnv;
	/**
	 * 是否在支付宝环境内
	 */
	private boolean alipayEnv;
	/**
	 * 是否启用快捷支付
	 */
	private boolean quickPayEnabled;
	/**
	 * 是否强制扣款
	 */
	private boolean forceDeduct;
	/**
	 * 宿主侧传入的操作人 ID
	 */
	private String operatorUserId;
	/**
	 * 支付备注
	 */
	private String remark;
	/** 用户ip */
	private final String clientIp;
	//额外参数
	private final Map<String, String> extra;
}
