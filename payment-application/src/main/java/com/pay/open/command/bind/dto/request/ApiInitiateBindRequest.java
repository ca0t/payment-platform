package com.pay.open.command.bind.dto.request;

import com.pay.domain.enums.mode.BindMode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 发起绑卡请求。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiInitiateBindRequest {
    /**
     * 用户 ID
     */
    private Long userId;
    /**
     * 绑卡组号；为空表示单次独立绑卡
     */
    private String groupNo;
    /**
     * 指定通道编码
     */
    private String channelCode;
    /**
     * 绑卡模式
     */
    private BindMode bindMode;
    /**
     * 银行卡号明文
     */
    private String bankCardNo;
    /**
     * 开户名
     */
    private String bankName;
    /**
     * 支行名称
     */
    private String bankBranchName;
    private String bankShortName;
    /**
     * 银行联行号
     */
    private String bankCnaps;
    /**
     * 路由绑卡时可按通道传入银行编码映射，key=channelCode，value=bankCode。
     */
    private Map<String, String> bankCnapsMap;
    //回调地址
    private String notifyUrl;
    /**
     * 银行预留手机号
     */
    private String mobile;
    /**
     * 持卡人姓名
     */
    private String userName;
    /**
     * 身份证号
     */
    private String idCardNo;
    /**
     * 卡类型，默认通常为借记卡
     */
    private String cardType;
    /**
     * 宿主侧传入的操作人 ID。
     */
    private String operatorUserId;
    private String clientIp;
    /**
     * 绑卡成功后跳转单h5页面
     */
    private String returnUrl;
    //额外参数
    private Map<String, String> extra;
}
