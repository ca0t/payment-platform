package com.pay.open.command.bind.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 创建绑卡组流程请求。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiCreateBindGroupRequest {

    /**
     * 用户 ID
     */
    private Long userId;
    private String bankCardNo;
    private String bankName;
    /**
     * 支行名称
     */
    private String bankBranchName;
    private String bankShortName;
    /**
     * 各通道银行编码快照
     */
    private String bankCodeSnapshot;
    private String mobile;
    private String userName;
    private String idCardNo;
    @Builder.Default
    private String cardType = "DEBIT";
    /**
     * 换绑来源组号。
     */
    private String changeGroupNo;
}
