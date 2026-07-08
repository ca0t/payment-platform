package com.pay.open.admin;

import com.pay.open.admin.dto.PageResult;
import com.pay.open.admin.convert.AdminQueryMapper;
import com.pay.admin.dto.request.PayOrderQuery;
import com.pay.domain.entity.PlatformPayOrderDO;
import com.pay.domain.enums.status.BillPaymentSessionStatus;
import com.pay.exception.PaymentException;
import com.pay.idempotent.PlatformIdempotentService;
import com.pay.open.admin.dto.response.BillPaymentSessionResponse;
import com.pay.open.admin.dto.response.PayOrderDetailResponse;
import com.pay.open.admin.dto.response.PayOrderResponse;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.pay.open.admin.dto.response.OrderOpLogItemResponse;
import com.pay.service.PlatformBillPaymentSessionService;
import com.pay.service.PlatformPayOrderService;
import com.pay.service.PlatformRefundOrderService;
import com.pay.service.pay.PlatformPaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PayOrderAdminService {

    private static final String IDEMPOTENT_PREFIX = "pay:";

    private final PlatformPayOrderService platformPayOrderService;
    private final PlatformBillPaymentSessionService platformBillPaymentSessionService;
    private final PlatformRefundOrderService platformRefundOrderService;
    private final PlatformIdempotentService idempotentService;
    private final PlatformPaymentService platformPaymentService;
    private final OrderOpLogSupport orderOpLogSupport;
    private final AdminQueryMapper adminQueryMapper;

    public PageResult<PayOrderResponse> pageQuery(PayOrderQuery query) {
        Page<?> page = PageHelper.startPage(query.getPage(), query.getPageSize());
        java.util.List<PlatformPayOrderDO> list =
                platformPayOrderService.selectByQuery(adminQueryMapper.toPayOrderQueryCondition(query));
        return PageResult.of(page.getTotal(), page.getPageNum(), page.getPageSize(),
                adminQueryMapper.toPayOrderResponseList(list));
    }

    public PayOrderDetailResponse detail(String payNo) {
        PlatformPayOrderDO pay = platformPayOrderService.selectByPayNo(payNo)
                .orElseThrow(() -> new PaymentException("NOT_FOUND", "支付流水不存在: " + payNo));

        PayOrderDetailResponse response = new PayOrderDetailResponse();
        response.setId(pay.getId());
        response.setPayNo(pay.getPayNo());
        response.setBizBillNo(pay.getBizBillNo());
        response.setBizOrderNo(pay.getBizOrderNo());
        response.setThisAmount(pay.getThisAmount());
        response.setChannelCode(pay.getChannelCode());
        response.setPayMode(pay.getPayMode());
        response.setPaySource(pay.getPaySource());
        response.setOperatorUserId(pay.getOperatorUserId());
        response.setRemark(pay.getRemark());
        response.setStatus(pay.getStatus());
        response.setForceDeduct(pay.getForceDeduct());
        response.setChannelTraceNo(pay.getChannelTraceNo());
        response.setPaidAt(pay.getPaidAt());
        response.setFailCode(pay.getFailCode());
        response.setFailMsg(pay.getFailMsg());
        response.setCreatedAt(pay.getCreatedAt());

        platformBillPaymentSessionService.selectByBizBillNo(pay.getBizBillNo()).ifPresent(session -> {
            response.setTotalAmount(session.getTotalAmount());
            response.setPaidAmount(session.getPaidAmount());
            response.setSessionStatus(session.getStatus());
        });

        response.setRefunds(adminQueryMapper.toRefundOrderResponseList(platformRefundOrderService.selectByPayNo(payNo)));
        response.setOpLogs(adminQueryMapper.toOpLogResponseList(orderOpLogSupport.queryByBizNos(pay.getPayNo(), pay.getBizOrderNo()))
                .stream()
                .map(item -> {
                    OrderOpLogItemResponse log = new OrderOpLogItemResponse();
                    log.setId(item.getId());
                    log.setBizNo(item.getBizNo());
                    log.setChannelCode(item.getChannelCode());
                    log.setOpType(item.getOpType());
                    log.setReqSource(item.getReqSource());
                    log.setResultStatus(item.getResultStatus());
                    log.setFailCode(item.getFailCode());
                    log.setFailMsg(item.getFailMsg());
                    log.setDurationMs(item.getDurationMs());
                    log.setTraceId(item.getTraceId());
                    log.setBizRequest(item.getBizRequest());
                    log.setChannelRequest(item.getChannelRequest());
                    log.setChannelResponse(item.getChannelResponse());
                    log.setCreatedAt(item.getCreatedAt());
                    return log;
                })
                .collect(java.util.stream.Collectors.toList()));
        return response;
    }

    public BillPaymentSessionResponse sessionDetail(String bizBillNo) {
        return adminQueryMapper.toBillPaymentSessionResponse(
                platformBillPaymentSessionService.selectByBizBillNo(bizBillNo).orElse(null));
    }

    public BillPaymentSessionResponse allowRepeatPay(String bizBillNo) {
        String normalizedBizBillNo = normalizeBizBillNo(bizBillNo);
        Optional<com.pay.domain.entity.PlatformBillPaymentSessionDO> sessionOptional =
                platformBillPaymentSessionService.selectByBizBillNo(normalizedBizBillNo);
        List<PlatformPayOrderDO> activePays = platformPayOrderService.selectActiveByBizBillNo(normalizedBizBillNo);
        if (activePays != null && !activePays.isEmpty()) {
            throw new PaymentException("ACTIVE_PAY_EXISTS", "账单存在未完成支付，不能放开重复支付: " + normalizedBizBillNo);
        }

        idempotentService.clear(IDEMPOTENT_PREFIX + normalizedBizBillNo);
        sessionOptional
                .filter(session -> session.getStatus() == BillPaymentSessionStatus.PAID)
                .ifPresent(session -> platformBillPaymentSessionService.updateStatus(normalizedBizBillNo, BillPaymentSessionStatus.PARTIAL));
        return sessionDetail(normalizedBizBillNo);
    }

    private String normalizeBizBillNo(String bizBillNo) {
        if (bizBillNo == null || bizBillNo.trim().isEmpty()) {
            throw new PaymentException("MISSING_BIZ_BILL_NO", "业务账单号不能为空");
        }
        return bizBillNo.trim();
    }
}
