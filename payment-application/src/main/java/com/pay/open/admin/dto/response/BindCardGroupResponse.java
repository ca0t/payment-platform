package com.pay.open.admin.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.type.CardType;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class BindCardGroupResponse {
	private String groupNo;
	private Long userId;
	private String bankCardNoMask;
	private CardType cardType;
	private String channelCodes;
	private String cardIds;
	private Integer cardCount;
	private List<BindCardItemResponse> cards;
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime createdAt;
	@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime updatedAt;
}
