package com.pay.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.status.CardStatus;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户通道卡 DO，表示用户在某个通道上的已落库绑卡记录。
 */
@Data
@TableName("platform_bind_card")
public class PlatformBindCardDO {
	/**
	 * 主键 ID，自增
	 */
	@TableId(type = IdType.AUTO)
	private Long id;

	/**
	 * 用户 ID
	 */
	private Long userId;

	/**
	 * 绑卡组号
	 */
	private String bindGroupNo;

	/**
	 * 渠道编码
	 */
	private String channelCode;

	/**
	 * 绑卡订单号
	 */
	private String bindOrderNo;

	/**
	 * 授权码（加密）
	 */
	private String authCodeEnc;

	/**
	 * 银行卡号（掩码）
	 */
	private String bankCardNoMask;

	/**
	 * 持卡人姓名
	 */
	private String userName;

	/**
	 * 银行预留手机号
	 */
	private String mobile;

	/**
	 * 银行名称
	 */
	private String bankName;

	/**
	 * 支行名称
	 */
	private String bankBranchName;

	/**
	 * 银行编码
	 */
	private String bankCode;

	/**
	 * 银行卡编码
	 */
	private String bankCardCode;

	/**
	 * 银行联行号
	 */
	private String bankCardCnaps;

	/**
	 * 卡类型
	 */
	private String cardType;

	/**
	 * 支付方式标签
	 */
	private String payTypeLabel;

	/**
	 * 状态
	 * ACTIVE 激活
	 * DISABLED 禁用
	 */
	private CardStatus status;

	/**
	 * 绑卡时间
	 */
	@TableField(fill = FieldFill.INSERT)
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime boundAt;
}
