package com.pay.open.admin.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.SignScheme;
import com.pay.domain.enums.mode.BindMode;
import com.pay.domain.enums.mode.PayMode;
import com.pay.domain.enums.mode.PayoutMode;
import com.pay.domain.enums.mode.RefundMode;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
public class ChannelConfigResponse {
    private String        channelCode;
    private String        channelName;
    private String        adapterType;
    private String        apiUrl;
    private SignScheme    signScheme;
    private String        bindCallbackUrl;
    private String        payCallbackUrl;
    private String        payoutCallbackUrl;
    private String        refundCallbackUrl;
    private String        bindModes;
    private String        payModes;
    private String        payoutModes;
    private String        refundModes;
    private String        resultModes;
    private String        extraConfig;
    private boolean       supportBind;
    private boolean       supportPay;
    private boolean       supportPayout;
    private boolean       supportRefund;
    private boolean       supportUnbind;
    private boolean       supportCancel;
    private int           callbackTimeoutSec;
    private boolean       enabled;
    /** 公钥明文展示，私钥/密钥只展示是否已配置，不回显原文 */
    private String        secretKey;
    private String        publicKey;
    private String        privateKey;
    private String        md5Secret;
    private String        certPrivatePath;
    private String        certPublicPath;
    private String        certPassword;
    private boolean       privateKeyConfigured;
    private boolean       md5SecretConfigured;
    private boolean       certConfigured;
    /** 是否已在 ChannelRegistry 中注册（有 Adapter 实现） */
    private boolean       adapterRegistered;
    /** 适配器状态说明 */
    private String        adapterStatusMessage;
    /** 当前进程内存中的通道配置快照 */
    private Map<String, Object> memoryConfig;
    /** 当前通道配置是否已加载到内存 */
    private boolean       memoryConfigLoaded;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    private String merchantId;
    private String appId;

    // 列表页额外字段
    private List<PayMode> supportedPayModes;
    private List<BindMode> supportedBindModes;
    private List<PayoutMode> supportedPayoutModes;
    private List<RefundMode> supportedRefundModes;
}
