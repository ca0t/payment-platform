package com.pay.open.command.bind.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 查询绑卡组当前进度请求。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiQueryBindGroupRequest {

    /**
     * 绑卡组号
     */
    private String groupNo;

    /**
     * 用户 ID，用于做归属校验
     */
    private Long userId;

    /**
     * 宿主侧传入的操作人 ID。
     */
    private String operatorUserId;
}
