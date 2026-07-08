package com.pay.query.request;

import com.pay.channel.ChannelResult;
import com.pay.domain.enums.mode.BindMode;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class BindGroupFlowQueryCondition {

    private String groupNo;
    private Long userId;
    private BindMode bindMode;
    private ChannelResult.Status status;
    private String currentChannelCode;
    private LocalDateTime beginTime;
    private LocalDateTime endTime;
    private List<Long> userIdList;
}
