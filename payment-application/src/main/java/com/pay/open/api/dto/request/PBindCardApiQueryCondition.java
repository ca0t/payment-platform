package com.pay.open.api.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.status.CardStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PBindCardApiQueryCondition{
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
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime boundAt;
}
