package com.pay.channel;

import com.pay.config.PlatformChannelConfig;
import com.pay.domain.enums.mode.PayMode;
import com.pay.util.PlatformCashUtils;
import lombok.Builder;
import lombok.Getter;

import java.util.Map;

/**
 * 支付请求（Adapter 入参）。
 * 封装发起/确认/查询支付所需的上下文字段。
 */
@Getter
@Builder
public class PayRequest {
    /** 支付流水号 */
    private final String payNo;
    /** 业务订单号 */
    private final String bizOrderNo;
    /** 用户 ID */
    private final Long userId;
    /** 支付金额，单位：分 */
    private final Long amount;
    /** 支付渠道编码 */
    private final String channelCode;
    /** 支付方式，由路由引擎注入 */
    private final PayMode payMode;
    /** 用户绑卡协议号 */
    private final String authCode;
    /** 支付订单快照，供适配器按需读取支付上下文 */
    private final PayOrderSnapshot payOrderSnapshot;
    /** 绑卡快照，供适配器按需读取绑卡上下文 */
    private final BindCardSnapshot bindCardSnapshot;
    /** 短信验证码，仅在 confirmPay 时传入 */
    private final String smsCode;
    /** 渠道交易流水号，在 confirmPay 或 queryPay 时传入 */
    private final String channelTraceNo;
    /** 异步通知地址 */
    private final String notifyUrl;
    /** 支付成功页面跳转地址 */
    private final String returnUrl;
    /** 支付标题 */
    private final String subject;
    /** 支付备注 */
    private final String remark;
    /** 用户ip */
    private final String clientIp;
    /** 扩展参数 */
    private final Map<String, String> extra;

    /**
     * 便捷方法：取扩展参数，不存在时返回 defaultValue。
     *
     * @param key 扩展参数键
     * @param defaultValue 缺省值
     * @return 参数值或缺省值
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
     * @param key 扩展参数键
     * @return 参数值，可能为 null
     */
    public String getExtra(String key) {
        return getExtra(key,null);
    }

    /**
     * 获取金额的元字符串表示（保留两位小数）。
     *
     * @return 元金额字符串
     */
    public String getAmountYuan() {
        return PlatformCashUtils.toYuanStr(this.amount);
    }

    private Long logId;
    private PlatformChannelConfig config;
}
