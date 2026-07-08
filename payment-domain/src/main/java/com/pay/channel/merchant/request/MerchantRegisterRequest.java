package com.pay.channel.merchant.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 支付通道商户开户请求参数
 *
 * @author wangyi
 * @date 2026/5/12
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantRegisterRequest {

    /* ============================== 商户基本信息 ============================== */

    /** 商户名称 */
    private String merchantName;
    /** 商户简称 */
    private String merchantShortName;
    /** 商户类型：企业 / 个体工商户 / 个人 */
    private String merchantType;
    /** 统一社会信用代码 */
    private String merchantCreditCode;
    /** 经营地址 */
    private String merchantAddress;
    /** 经营范围 */
    private String businessScope;
    /** 行业编码（MCC） */
    private String industryCode;
    /** 营业执照照片 URL */
    private String businessLicenseUrl;
    /** 组织机构代码（部分通道三证合一后仍需） */
    private String organizationCode;
    /** 纳税人识别号（与信用代码不同时） */
    private String taxpayerId;

    /* ============================== 法人信息 ============================== */

    /** 法人姓名 */
    private String legalName;
    /** 证件类型：身份证 / 护照 / 港澳通行证 */
    private String legalCardType;
    /** 证件号码 */
    private String legalCardId;
    /** 身份证正面照片 URL */
    private String legalCardFrontUrl;
    /** 身份证反面照片 URL */
    private String legalCardBackUrl;
    /** 法人手机号 */
    private String legalMobile;
    /** 法人邮箱 */
    private String legalEmail;

    /* ============================== 联系人信息（部分通道要求） ============================== */

    /** 联系人姓名 */
    private String contactName;
    /** 联系人手机号 */
    private String contactMobile;
    /** 联系人邮箱 */
    private String contactEmail;

    /* ============================== 结算账户信息 ============================== */

    /** 账户类型：对公 / 对私 */
    private String accountType;
    /** 开户名称 */
    private String accountName;
    /** 银行账号 */
    private String accountNo;
    /** 开户银行名称 */
    private String bankName;
    /** 银行编码 */
    private String bankCode;
    /** 开户支行名称 */
    private String bankBranchName;
    /** 联行号（人行清算用） */
    private String bankBranchCode;
    /** 银联号（银联清算用，和联行号是两码事） */
    private String unionPayCode;
    /** 开户行所在省编码 */
    private String bankProvinceId;
    /** 开户行所在市编码 */
    private String bankCityId;
    /** 开户行所在区编码 */
    private String bankDistrictId;
    /** 结算账户证明（开户许可证 / 结算卡正面）URL */
    private String settleProofUrl;

    /* ============================== 经营信息 ============================== */

    /** 网站地址 */
    private String website;
    /** APP 名称 */
    private String appName;
    /** APP 包名 */
    private String appPackageName;
    /** APP 下载地址 */
    private String appDownloadUrl;
    /** 客服电话 */
    private String servicePhone;
    /** 商品或服务描述 */
    private String productDescription;
    /** 门店地址（有实体店时必填） */
    private String storeAddress;
    /** 经营时间段-起始 HH:mm */
    private String operatePeriodFrom;
    /** 经营时间段-结束 HH:mm */
    private String operatePeriodTo;

    /* ============================== 结算与费率 ============================== */

    /** 结算周期：T+1 / D+1 / T+0 */
    private String settleCycle;
    /** 结算方式：自动 / 手动提现 */
    private String settleMode;
    /** 最低结算金额 */
    private BigDecimal minSettleAmount;
    /** 最高结算金额 */
    private BigDecimal maxSettleAmount;
    /** 支付费率 */
    private BigDecimal payRate;
    /** 代付费率 */
    private BigDecimal withdrawRate;

    /* ============================== 风控与限额 ============================== */

    /** 单日交易限额 */
    private BigDecimal dailyMaxAmount;
    /** 单笔最低金额 */
    private BigDecimal singleMinAmount;
    /** 单笔最高金额 */
    private BigDecimal singleMaxAmount;
    /** 商户风险等级 */
    private String riskLevel;

    /* ============================== 通道特有 ============================== */

    /** 平台类型：小程序 / 公众号 / APP / PC网站 / H5 */
    private String platformType;
    /** 异步通知地址（部分通道开户即固定） */
    private String notifyUrl;
    /** 子商户号（渠道商模式） */
    private String subMerchantId;
    /** 上级商户号（渠道商模式） */
    private String parentMerchantId;
    /** 特殊行业资质文件 URL 列表（食品经营许可证、ICP 证等） */
    private List<String> qualificationUrls;
    /** 入网协议扫描件 URL */
    private String contractUrl;
    /** 门头照 / 经营场所照片 URL */
    private String doorPhotoUrl;
    /** 清算证明 URL */
    private String clearingCertUrl;

    /* ============================== 扩展参数（通道差异字段兜底） ============================== */

    /** 各通道私有扩展参数 */
    private Map<String, Object> extra;
}
