package com.pay.open.admin.dto.response;

import lombok.Data;

import java.util.List;

@Data
public class BindGroupFlowDetailResponse {
    private BindGroupFlowResponse groupFlow;
    private BindGroupResponse group;
    private List<BindOrderResponse> bindOrders;
    private List<BindCardResponse> cards;
}
