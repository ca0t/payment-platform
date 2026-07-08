package com.pay.open.admin.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import com.pay.domain.enums.mode.BindMode;
import com.pay.domain.enums.type.CardType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class BindGroupFlowResponse {
    private String groupNo;
    private Long userId;
    private BindMode bindMode;
    private String bankCardNoEnc;
    private String bankCardNoMask;
    private String bankName;
    private String bankShortName;
    private String bankCodeSnapshot;
    private String mobile;
    private String userName;
    private String idCardNoEnc;
    private CardType cardType;
    private String changeGroupNo;
    private String routeSnapshot;
    private Integer totalChannels;
    private Integer triedChannels;
    private Integer successChannels;
    private String currentBindOrderNo;
    private String currentChannelCode;
    private ChannelResult.Status status;
    private String failReason;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
