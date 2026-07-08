package com.pay.open.admin.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ChannelSupportBankResponse {

    private Long id;

    private String channelCode;

    private String bankName;

    private String bankCode;

    private String bankShortName;

    private String bankCardCode;

    private String bankCardCnaps;

    private String supportType;

    private Integer status;

    private String remark;

    private String updatedBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
