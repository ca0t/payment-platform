package com.pay.channel;

import com.pay.config.PlatformChannelConfig;
import lombok.Builder;
import lombok.Getter;

import java.util.Map;

/**
 * 退款请求。
 * 封装发起/查询退款所需参数。
 */
@Getter
@Builder
public class RefundRequest {
    /** 退款单号 */
    private final String refundNo;
    /** 支付单号 */
    private final String payNo;
    /** 原支付通道流水号 */
    private final String channelTraceNo;
    /** 原支付金额 */
    private final Long   originalAmount;
    /** 本次退款金额 */
    private final Long   refundAmount;
    /** 通道编码 */
    private final String channelCode;
    /** 退款订单快照，供适配器按需读取退款上下文 */
    private final RefundOrderSnapshot refundOrderSnapshot;
    /** 支付订单快照，供适配器按需读取原支付上下文 */
    private final PayOrderSnapshot payOrderSnapshot;
    /** 退款原因 */
    private final String refundReason;
    /** 查询退款时传入的流水号 (queryRefund) */
    private final String queryTraceNo;
    /** 异步通知地址 */
    private final String notifyUrl;
    /** 用户ip */
    private final String clientIp;
    //额外参数
    private final Map<String, String> extra;

    /**
     * 便捷方法：取扩展参数，不存在时返回 defaultValue。
     *
     * @param key 键
     * @param defaultValue 缺省值
     * @return 值或缺省值
     */
    public String getExtra(String key, String defaultValue) {
        return extra.getOrDefault(key, defaultValue);
    }

    /**
     * 便捷方法：取扩展参数。
     *
     * @param key 键
     * @return 值，可能为 null
     */
    public String getExtra(String key) {
        return extra.get(key);
    }

    private final Long logId;
    private final PlatformChannelConfig config;
}
