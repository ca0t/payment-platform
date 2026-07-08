package com.pay.open.command.bind.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 确认绑卡请求，用于提交短信验证码完成绑卡。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiConfirmBindRequest {
    /**
     * 绑卡订单号
     */
    private String bindOrderNo;
    /**
     * 短信验证码
     */
    private String smsCode;
    /**
     * 企业小额打款验证金额，单位分
     */
    private String amount;
    /**
     * 验证方式，兼容 10/11/12/13/20
     */
    private String verifyWay;
    /**
     * 信用卡 CVN2
     */
    private String cvn2;
    /**
     * 信用卡有效期，YYMM
     */
    private String validDate;
    /**
     * 宿主侧传入的操作人 ID。
     */
    private String operatorUserId;
    private String clientIp;
    //额外参数
    private Map<String, String> extra;
}
