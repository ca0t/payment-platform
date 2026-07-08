package com.pay.open.admin.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import com.pay.domain.enums.mode.PayMode;
import com.pay.domain.enums.mode.PaySource;
import com.pay.domain.enums.status.BillPaymentSessionStatus;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class PayOrderDetailResponse {
    // 支付流水
    private Long          id;
    private String        payNo;
    private String        bizBillNo;
    private String        bizOrderNo;
    private Long          thisAmount;
    private String        channelCode;
    private PayMode       payMode;
    private PaySource     paySource;
    private String        operatorUserId;
    private String        remark;
    private ChannelResult.Status
                          status;
    private Boolean       forceDeduct;
    private String        channelTraceNo;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime paidAt;
    private String        failCode;
    private String        failMsg;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    // 账单会话快照
    private Long   totalAmount;
    private Long   paidAmount;
    private BillPaymentSessionStatus sessionStatus;

    // 关联退款列表
    private List<RefundOrderResponse> refunds;

    // 关联业务日志
    private List<OrderOpLogItemResponse> opLogs;
}
