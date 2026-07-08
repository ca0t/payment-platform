package com.pay.admin.dto.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class ChannelSupportBankRequest {

    @NotBlank(message = "通道标识不能为空")
    private String channelCode;

    @NotBlank(message = "银行名称不能为空")
    private String bankName;

    @NotBlank(message = "银行编码不能为空")
    private String bankCode;

    @NotBlank(message = "银行简称不能为空")
    private String bankShortName;

    private String bankCardCode;

    private String bankCardCnaps;

    private String supportType;

    private Integer status;

    private String remark;

    private String updatedBy;
}
