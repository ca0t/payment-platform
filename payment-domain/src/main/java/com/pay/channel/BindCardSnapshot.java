package com.pay.channel;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * 绑卡快照。
 * 避免适配器直接依赖绑卡持久化对象。
 */
@Getter
@Builder
public class BindCardSnapshot {

    private final Long userCardId;
    private final Long userId;
    private final String channelCode;
    private final String bindOrderNo;
    private final String authCode;
    private final String bankCardNoMask;
    private final String userName;
    private final String mobile;
    private final String bankName;
    private final String bankCode;
    private final String bankCardCode;
    private final String bankCardCnaps;
    private final String cardType;
    private final String payTypeLabel;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime boundAt;
}
