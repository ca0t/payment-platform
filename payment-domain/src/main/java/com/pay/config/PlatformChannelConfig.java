package com.pay.config;

import com.pay.domain.enums.mode.BindMode;
import com.pay.domain.enums.mode.PayMode;
import com.pay.domain.enums.mode.PayoutMode;
import com.pay.domain.enums.mode.RefundMode;
import com.pay.domain.enums.mode.ResultMode;
import com.pay.domain.enums.SignScheme;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 通道运行时配置 POJO（热加载时替换整个对象，不可变更字段，仅整体替换）。
 * 包含能力声明、商户鉴权信息与通道自定义扩展参数。
 */
@Data
public class PlatformChannelConfig {
    // ─── 通用字段 ───────────────────────────────────────
    /** 通道编码 */
    private String          channelCode;
    /** 通道名称 */
    private String          channelName;
    /** 适配器类名 */
    private String          adapterType;
    /** 接口地址 */
    private String          apiUrl;
    /** 绑卡回调地址 */
    private String          bindCallbackUrl;
    /** 支付回调地址 */
    private String          payCallbackUrl;
    /** 代付回调地址 */
    private String          payoutCallbackUrl;
    /** 退款回调地址 */
    private String          refundCallbackUrl;
    /** 签名方案 */
    private SignScheme      signScheme;
    /** 是否启用 */
    private Boolean         enabled;
    /** 是否支持绑卡 */
    private Boolean         supportBind;
    /** 是否支持支付 */
    private Boolean         supportPay;
    /** 是否支持代付 */
    private Boolean         supportPayout;
    /** 是否支持退款 */
    private Boolean         supportRefund;
    /** 是否支持解绑卡 */
    private Boolean         supportUnbind;
    /** 是否支持取消支付 */
    private Boolean         supportCancel;
    /** 回调超时时间（秒） */
    private Integer         callbackTimeoutSec;
    /** 支持的绑卡模式集合 */
    private Set<BindMode>   bindModes;
    /** 支持的支付模式集合 */
    private Set<PayMode>    payModes;
    /** 支持的代付模式集合 */
    private Set<PayoutMode> payoutModes;
    /** 支持的退款模式集合 */
    private Set<RefundMode> refundModes;
    /** 支持的结果通知模式集合 */
    private Set<ResultMode> resultModes;

    // ─── 商户鉴权配置（已解密，内存中使用）────────────────
    /** 商户 ID */
    private String          merchantId;
    /** appid / 应用id */
    private String          appId;
    /** 密钥 */
    private String          secretKey;
    /** 公钥 */
    private String          publicKey;
    /** 私钥 */
    private String          privateKey;
    /** 已解密的 MD5 密钥 */
    private String          md5Secret;
    /** SSL私钥证书地址 */
    private String          certPrivatePath;
    /** SSL公钥证书地址 */
    private String          certPublicPath;
    /** SSL证书密码 */
    private String          certPassword;

    // ─── 通道专属扩展参数（JSON，通道自己解析）──────────────
    // 例如星云需要：{"productId":"P001","subMerchantId":"SUB001"}
    // 不同通道字段不同，统一用 Map 承载，不污染公共字段
    private Map<String, String> extra = new HashMap<>();
    /**
     * 额外配置的原始 JSON 字符串（如需完整透传或存档）。
     * 与 {@link #extra} 互补：extra 作为已解析的键值对使用。
     */
    private String          extraConfig;

    /**
     * 便捷方法：取扩展参数，不存在时返回 defaultValue。
     *
     * @param key          键
     * @param defaultValue 缺省值
     * @return 值或缺省值
     */
    public String getExtra(String key, String defaultValue) {
        if (extra == null) {
            return defaultValue;
        }
        return extra.getOrDefault(key, defaultValue);
    }

    /**
     * 便捷方法：取扩展参数。
     *
     * @param key 键
     * @return 值，可能为 null
     */
    public String getExtra(String key) {
        return getExtra(key, null);
    }
}
