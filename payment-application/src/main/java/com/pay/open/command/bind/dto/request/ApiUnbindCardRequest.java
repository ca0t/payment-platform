package com.pay.open.command.bind.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 解绑卡请求。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiUnbindCardRequest {
    /**
     * 用户 ID
     */
    private Long userId;
    /**
     * 用户卡记录 ID
     */
    private Long userCardId;
    /**
     * 宿主侧传入的操作人 ID。
     */
    private String operatorUserId;
    //额外参数
    private Map<String, String> extra;
}
