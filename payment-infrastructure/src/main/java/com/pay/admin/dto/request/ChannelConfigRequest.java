package com.pay.admin.dto.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class ChannelConfigRequest {

    @NotBlank(message = "通道标识不能为空")
    private String channelCode;

    @NotBlank(message = "通道名称不能为空")
    private String channelName;

    @NotBlank(message = "适配器名称不能为空")
    private String adapterType;

    @NotBlank(message = "接口地址不能为空")
    private String apiUrl;

    private String merchantId;
    private String appId;

    @NotBlank(message = "签名方案不能为空")
    private String signScheme;   // RSA / MD5 / HMAC_SHA256 / CERT_SSL

    /** 商户密钥 */
    private String secretKey;

    /** 私钥（明文，保存时加密；编辑时不传则不修改） */
    private String privateKey;

    private String publicKey;
    private String md5Secret;    // 明文，保存时加密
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
    private String bindCallbackUrl;
    private String payCallbackUrl;
    private String payoutCallbackUrl;
    private String refundCallbackUrl;

    private String bindModes;    // 逗号分隔，如 SMS_VERIFY,REDIRECT_H5

    private String payModes;     // 逗号分隔

    private String payoutModes;  // 逗号分隔

    private String refundModes;  // 逗号分隔

    @NotBlank(message = "结果模式不能为空")
    private String resultModes;  // 逗号分隔

    private String  extraConfig;
    private boolean supportBind = true;
    private boolean supportPay = true;
    private boolean supportPayout;
    private boolean supportRefund  = true;
    private boolean supportUnbind;
    private boolean supportCancel;
    private int     callbackTimeoutSec = 300;
}
