package com.pay.channel;

import com.pay.domain.enums.mode.BindMode;
import com.pay.domain.enums.mode.PayMode;
import com.pay.domain.enums.mode.ResultMode;
import com.pay.domain.enums.SignScheme;
import lombok.Builder;
import lombok.Getter;

import java.util.Set;

/**
 * 通道能力声明模型 —— 注册时一次性声明，路由引擎据此自动匹配。
 * 不可变对象，线程安全。
 */
@Getter
@Builder
public class ChannelCapability {

    // 通道编码
    private final String          channelCode;
    // 绑卡方式
    private final Set<BindMode>   supportedBindModes;
    // 支付方式
    private final Set<PayMode>    supportedPayModes;
    // 结果模式
    private final Set<ResultMode> resultModes;
    // 签名方案
    private final SignScheme      signScheme;
    // 是否支持代付
    private final boolean         supportPayout;
    // 是否支持退款
    private final boolean         supportRefund;
    // 是否支持解绑银行卡
    private final boolean         supportUnbind;
    // 是否支持取消支付
    private final boolean         supportCancel;
    // 回调超时秒数
    private final int             callbackTimeoutSec;

    /**
     * 是否支持指定支付方式
     */
    public boolean supportsPayMode(PayMode mode) {
        return supportedPayModes != null && supportedPayModes.contains(mode);
    }

    /**
     * 是否支持指定绑卡方式
     */
    public boolean supportsBindMode(BindMode mode) {
        return supportedBindModes != null && supportedBindModes.contains(mode);
    }

    /**
     * 是否支持指定结果模式
     */
    public boolean supportsResultMode(ResultMode mode) {
        return resultModes != null && resultModes.contains(mode);
    }
}
