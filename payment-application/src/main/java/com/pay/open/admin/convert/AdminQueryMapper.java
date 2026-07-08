package com.pay.open.admin.convert;

import com.pay.open.admin.dto.response.*;
import com.pay.admin.dto.request.BindGroupFlowQuery;
import com.pay.admin.dto.request.BindGroupQuery;
import com.pay.admin.dto.request.BindOrderQuery;
import com.pay.admin.dto.request.CompensationQuery;
import com.pay.admin.dto.request.OpLogQuery;
import com.pay.admin.dto.request.PayOrderQuery;
import com.pay.admin.dto.request.PayoutOrderQuery;
import com.pay.admin.dto.request.RefundOrderQuery;
import com.pay.domain.entity.PlatformBillPaymentSessionDO;
import com.pay.domain.entity.PlatformBindCardDO;
import com.pay.domain.entity.PlatformBindGroupDO;
import com.pay.domain.entity.PlatformBindOrderDO;
import com.pay.domain.entity.PlatformCompensationTaskDO;
import com.pay.domain.entity.PlatformOpLogDO;
import com.pay.domain.entity.PlatformPayOrderDO;
import com.pay.domain.entity.PlatformPayoutOrderDO;
import com.pay.domain.entity.PlatformRefundOrderDO;
import com.pay.query.request.BindGroupFlowQueryCondition;
import com.pay.query.request.BindGroupQueryCondition;
import com.pay.query.request.BindOrderQueryCondition;
import com.pay.query.request.CompensationQueryCondition;
import com.pay.query.request.PayOrderQueryCondition;
import com.pay.query.request.OpLogQueryCondition;
import com.pay.query.request.PayoutOrderQueryCondition;
import com.pay.query.request.RefundOrderQueryCondition;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface AdminQueryMapper {

	BindOrderQueryCondition toBindOrderQueryCondition(BindOrderQuery query);

	BindGroupFlowQueryCondition toBindGroupFlowQueryCondition(BindGroupFlowQuery query);

	BindGroupQueryCondition toBindGroupQueryCondition(BindGroupQuery query);

	PayOrderQueryCondition toPayOrderQueryCondition(PayOrderQuery query);

	PayoutOrderQueryCondition toPayoutOrderQueryCondition(PayoutOrderQuery query);

	RefundOrderQueryCondition toRefundOrderQueryCondition(RefundOrderQuery query);

	OpLogQueryCondition toOpLogQueryCondition(OpLogQuery query);

	CompensationQueryCondition toCompensationQueryCondition(CompensationQuery query);

	BindOrderResponse toBindOrderResponse(PlatformBindOrderDO response);

	List<BindOrderResponse> toBindOrderResponseList(List<PlatformBindOrderDO> list);

	BindGroupFlowResponse toBindGroupFlowResponse(PlatformBindGroupDO response);

	List<BindGroupFlowResponse> toBindGroupFlowResponseList(List<PlatformBindGroupDO> list);

	BindGroupResponse toBindGroupResponse(PlatformBindGroupDO response);

	List<BindGroupResponse> toBindGroupResponseList(List<PlatformBindGroupDO> list);

	BindCardResponse toBindCardResponse(PlatformBindCardDO response);

	List<BindCardResponse> toBindCardResponseList(List<PlatformBindCardDO> list);

	BindCardGroupResponse toBindCardGroupResponse(BindCardGroupResponse response);

	List<BindCardGroupResponse> toBindCardGroupResponseList(List<BindCardGroupResponse> list);

	BindCardItemResponse toBindCardItemResponse(BindCardItemResponse response);

	List<BindCardItemResponse> toBindCardItemResponseList(List<BindCardItemResponse> list);

	PayOrderResponse toPayOrderResponse(PlatformPayOrderDO response);

	List<PayOrderResponse> toPayOrderResponseList(List<PlatformPayOrderDO> list);

	BillPaymentSessionResponse toBillPaymentSessionResponse(PlatformBillPaymentSessionDO response);

	RefundOrderResponse toRefundOrderResponse(PlatformRefundOrderDO response);

	List<RefundOrderResponse> toRefundOrderResponseList(List<PlatformRefundOrderDO> list);

	PayoutOrderResponse toPayoutOrderResponse(PlatformPayoutOrderDO response);

	List<PayoutOrderResponse> toPayoutOrderResponseList(List<PlatformPayoutOrderDO> list);

	OpLogResponse toOpLogResponse(PlatformOpLogDO response);

	List<OpLogResponse> toOpLogResponseList(List<PlatformOpLogDO> list);

	CompensationTaskResponse toCompensationTaskResponse(PlatformCompensationTaskDO response);

	List<CompensationTaskResponse> toCompensationTaskResponseList(List<PlatformCompensationTaskDO> list);
}
