package com.pay.open.command.bind.dto.response;

import com.pay.channel.ChannelResult;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 解绑卡响应，返回解绑操作的结果与通道流水信息。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ApiUnbindCardResponse {
    /**
     * 用户卡记录 ID
     */
    private Long userCardId;
    /**
     * 用户 ID
     */
    private Long userId;
    /**
     * 关联绑卡订单号
     */
    private String bindOrderNo;
    /**
     * 通道编码
     */
    private String channelCode;
    /**
     * 脱敏银行卡号
     */
    private String bankCardNoMask;
    /**
     * 解绑状态
     */
    private ChannelResult.Status status;
    /**
     * 通道流水号
     */
    private String channelTraceNo;
    /**
     * 结果说明消息
     */
    private String message;
}
