package com.pay.open.command.bind.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 主动查询绑卡结果请求。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiQueryBindRequest {
    /**
     * 绑卡订单号
     */
    private String bindOrderNo;
    /**
     * 用户 ID，用于做归属校验
     */
    private Long userId;
    /**
     * 宿主侧传入的操作人 ID。
     */
    private String operatorUserId;
    //额外参数
    private Map<String, String> extra;
}
