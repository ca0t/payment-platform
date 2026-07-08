package com.pay.open.api.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PChannelConfigApiQueryCondition {
	/**
	 * 渠道编码，主键，由调用方输入
	 */
	private String channelCode;

	/**
	 * 渠道名称
	 */
	private String channelName;

	/**
	 * 适配器类名
	 */
	private String adapterType;

	/**
	 * 渠道 API 地址
	 */
	private String apiUrl;

	/**
	 * 商户号
	 */
	private String merchantId;

	/**
	 * appid / 应用id
	 */
	private String appId;

	/**
	 * 签名方案
	 */
	private String signScheme;

	/** 密钥 */
	private String secretKey;

	/**
	 * 私钥（加密存储）
	 */
	private String privateKeyEnc;

	/**
	 * 公钥
	 */
	private String publicKey;

	/**
	 * MD5 密钥（加密存储）
	 */
	private String md5SecretEnc;

	/**
	 * SSL私钥证书地址
	 */
	private String certPrivatePath;

	/**
	 * SSL公钥证书地址
	 */
	private String certPublicPath;

	/**
	 * SSL证书密码
	 */
	private String certPassword;

	/**
	 * 绑卡回调通知地址
	 */
	private String bindCallbackUrl;

	/**
	 * 支付回调通知地址
	 */
	private String payCallbackUrl;

	/**
	 * 代付回调通知地址
	 */
	private String payoutCallbackUrl;

	/**
	 * 退款回调通知地址
	 */
	private String refundCallbackUrl;

	/**
	 * 绑定模式配置
	 */
	private String bindModes;

	/**
	 * 支付模式配置
	 */
	private String payModes;

	/**
	 * 代付模式配置
	 */
	private String payoutModes;

	/**
	 * 退款模式配置
	 */
	private String refundModes;

	/**
	 * 结果通知模式配置
	 */
	private String resultModes;

	/**
	 * 扩展配置信息（JSON 格式）
	 */
	private String extraConfig;

	/**
	 * 渠道状态：0-禁用，1-启用
	 */
	private Integer status;

	/**
	 * 是否支持绑卡
	 */
	private Boolean supportBind;

	/**
	 * 是否支持支付
	 */
	private Boolean supportPay;

	/**
	 * 是否支持代付
	 */
	private Boolean supportPayout;

	/**
	 * 是否支持退款
	 */
	private Boolean supportRefund;

	/**
	 * 是否支持解绑卡
	 */
	private Boolean supportUnbind;

	/**
	 * 是否支持取消支付
	 */
	private Boolean supportCancel;

	/**
	 * 回调超时时间（秒）
	 */
	private Integer callbackTimeoutSec;

	/**
	 * 最后更新时间
	 */
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime updatedAt;
}
