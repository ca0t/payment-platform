package com.pay.channel;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult.Status;
import com.pay.domain.enums.action.BindNextAction;
import com.pay.domain.enums.mode.BindMode;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * 绑卡订单快照。
 * 避免适配器直接依赖绑卡订单持久化对象。
 */
@Getter
@Builder
public class BindOrderSnapshot {

    private final String bindOrderNo;
    private final Long userId;
    private final String groupNo;
    private final String channelCode;
    private final BindMode bindMode;
    private final Integer routeIndex;
    private final Status status;
    private final BindNextAction action;
    private final String channelTraceNo;
    private final String redirectUrl;
    private final String sceneParams;
    private final String bankCardNoMask;
    private final String cardType;
    private final String authCode;
    private final String failReason;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
