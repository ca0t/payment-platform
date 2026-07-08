package com.pay.channel;

import com.pay.config.PlatformChannelConfig;
import lombok.*;

import java.util.Map;

/**
 * 代付（打款）请求。
 * 封装发起/查询代付所需参数。
 */
@Data
@Builder
public class PayoutRequest {

    /** 三方代付单号 */
    private final String payoutNo;
    /** 业务订单号 */
    private final String bizOrderNo;
    /** 用户 ID */
    private final Long   userId;
    /** 金额（单位：分） */
    private final Long   amount;
    /** 渠道编码 */
    private final String channelCode;
    /** 代付订单快照，供适配器按需读取代付上下文 */
    private final PayoutOrderSnapshot payoutOrderSnapshot;
    /** 绑卡快照，供适配器按需读取银行卡上下文 */
    private final BindCardSnapshot bindCardSnapshot;
    /** 银行卡号 */
    private final String bankCardNo;
    /** 银行预留手机号 */
    private final String mobile;
    /** 银行名称 */
    private final String bankName;
    /** 账户姓名 */
    private final String accountName;
    /** 收款人证件号 */
    private final String idCardNo;
    /** 渠道流水号（查询时传入） */
    private final String channelTraceNo;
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
        return getExtra(key,null);
    }

    private Long logId;
    private PlatformChannelConfig config;
}
