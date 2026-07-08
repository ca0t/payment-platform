package com.pay.open.admin;

import com.pay.open.admin.dto.PageResult;
import com.pay.open.admin.convert.AdminQueryMapper;
import com.pay.admin.dto.request.RefundOrderQuery;
import com.pay.domain.entity.PlatformRefundOrderDO;
import com.pay.exception.PaymentException;
import com.pay.open.admin.dto.response.RefundOrderDetailResponse;
import com.pay.open.admin.dto.response.RefundOrderResponse;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.pay.open.admin.dto.response.OrderOpLogItemResponse;
import com.pay.service.PlatformRefundOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RefundOrderAdminService {

    private final PlatformRefundOrderService platformRefundOrderService;
    private final OrderOpLogSupport orderOpLogSupport;
    private final AdminQueryMapper adminQueryMapper;

    public PageResult<RefundOrderResponse> pageQuery(RefundOrderQuery query) {
        Page<?> page = PageHelper.startPage(query.getPage(), query.getPageSize());
        java.util.List<PlatformRefundOrderDO> list =
                platformRefundOrderService.selectByQuery(adminQueryMapper.toRefundOrderQueryCondition(query));
        return PageResult.of(page.getTotal(), page.getPageNum(), page.getPageSize(),
                adminQueryMapper.toRefundOrderResponseList(list));
    }

    public RefundOrderDetailResponse detail(String refundNo) {
        PlatformRefundOrderDO apiResponse = platformRefundOrderService.selectByRefundNo(refundNo)
                .orElseThrow(() -> new PaymentException("NOT_FOUND", "退款订单不存在: " + refundNo));
        RefundOrderDetailResponse response = new RefundOrderDetailResponse();
        response.setRefundNo(apiResponse.getRefundNo());
        response.setPayNo(apiResponse.getPayNo());
        response.setRefundAmount(apiResponse.getRefundAmount());
        response.setChannelCode(apiResponse.getChannelCode());
        response.setStatus(apiResponse.getStatus());
        response.setChannelTraceNo(apiResponse.getChannelTraceNo());
        response.setRefundReason(apiResponse.getRefundReason());
        response.setCreatedAt(apiResponse.getCreatedAt());
        response.setUpdatedAt(apiResponse.getUpdatedAt());
        response.setOpLogs(adminQueryMapper.toOpLogResponseList(orderOpLogSupport.queryByBizNos(apiResponse.getRefundNo())).stream().map(item -> {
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
        }).collect(java.util.stream.Collectors.toList()));
        return response;
    }
}
