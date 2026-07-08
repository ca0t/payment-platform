package com.pay.open.admin;

import com.pay.open.admin.dto.PageResult;
import com.pay.open.admin.convert.AdminQueryMapper;
import com.pay.admin.dto.request.PayoutOrderQuery;
import com.pay.domain.entity.PlatformPayoutOrderDO;
import com.pay.exception.PaymentException;
import com.pay.open.admin.dto.response.PayoutOrderDetailResponse;
import com.pay.open.admin.dto.response.PayoutOrderResponse;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.pay.open.admin.dto.response.OrderOpLogItemResponse;
import com.pay.service.PlatformPayoutOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PayoutOrderAdminService {

    private final PlatformPayoutOrderService platformPayoutOrderService;
    private final OrderOpLogSupport orderOpLogSupport;
    private final AdminQueryMapper adminQueryMapper;

    public PageResult<PayoutOrderResponse> pageQuery(PayoutOrderQuery query) {
        Page<?> page = PageHelper.startPage(query.getPage(), query.getPageSize());
        java.util.List<PlatformPayoutOrderDO> list =
                platformPayoutOrderService.selectByQuery(adminQueryMapper.toPayoutOrderQueryCondition(query));
        return PageResult.of(page.getTotal(), page.getPageNum(), page.getPageSize(),
                adminQueryMapper.toPayoutOrderResponseList(list));
    }

    public PayoutOrderDetailResponse detail(String payoutNo) {
        PlatformPayoutOrderDO apiResponse = platformPayoutOrderService.selectByPayoutNo(payoutNo)
                .orElseThrow(() -> new PaymentException("NOT_FOUND", "代付订单不存在: " + payoutNo));
        PayoutOrderDetailResponse response = new PayoutOrderDetailResponse();
        response.setPayoutNo(apiResponse.getPayoutNo());
        response.setBizOrderNo(apiResponse.getBizOrderNo());
        response.setAttemptNo(apiResponse.getAttemptNo());
        response.setUserId(apiResponse.getUserId());
        response.setBankCardId(apiResponse.getBankCardId());
        response.setBankCardNoEnc(apiResponse.getBankCardNoEnc());
        response.setAmount(apiResponse.getAmount());
        response.setChannelCode(apiResponse.getChannelCode());
        response.setStatus(apiResponse.getStatus());
        response.setChannelTraceNo(apiResponse.getChannelTraceNo());
        response.setSettledAt(apiResponse.getSettledAt());
        response.setFailCode(apiResponse.getFailCode());
        response.setFailMsg(apiResponse.getFailMsg());
        response.setCreatedAt(apiResponse.getCreatedAt());
        response.setUpdatedAt(apiResponse.getUpdatedAt());
        response.setOpLogs(adminQueryMapper.toOpLogResponseList(orderOpLogSupport.queryByBizNos(apiResponse.getPayoutNo())).stream().map(item -> {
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
