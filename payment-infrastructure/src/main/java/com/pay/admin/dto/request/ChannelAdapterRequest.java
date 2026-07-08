package com.pay.admin.dto.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class ChannelAdapterRequest {

    @NotBlank(message = "适配器标识不能为空")
    private String adapterType;

    @NotBlank(message = "适配器名称不能为空")
    private String adapterName;
}
