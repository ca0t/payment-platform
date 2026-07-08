package com.pay.service.bind.command;


/**
 * CreateBindGroupCmd
 *
 * @author wangyi.
 * @date 2026/4/13 11:30
 */

@lombok.Data
@lombok.Builder
public class CreateBindGroupCmd {
 /**
  * 用户 ID
  */
 private Long userId;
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
  * 各通道银行编码快照
  */
 private String bankCodeSnapshot;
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
  * 卡类型，默认借记卡
  */
 @lombok.Builder.Default
 private String cardType = "DEBIT";
 /**
  * 换绑来源组号
  */
 private String changeGroupNo;
}
