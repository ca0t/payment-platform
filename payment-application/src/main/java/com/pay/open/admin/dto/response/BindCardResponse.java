package com.pay.open.admin.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.status.CardStatus;
import com.pay.domain.enums.type.CardType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class BindCardResponse {
	private Long id;
	private Long userId;
	private String bindGroupNo;
	private String channelCode;
	private String bindOrderNo;
	private String authCodeEnc;
	private String bankCardNoMask;
	private String userName;
	private String mobile;
	private String bankName;
	private CardType cardType;
	private String payTypeLabel;
	private CardStatus status;
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime boundAt;
}
