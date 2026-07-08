package com.pay.open.admin;

import com.pay.open.admin.dto.PageResult;
import com.pay.open.admin.convert.AdminQueryMapper;
import com.pay.admin.dto.request.BindGroupFlowQuery;
import com.pay.admin.dto.request.BindGroupQuery;
import com.pay.channel.ChannelResult;
import com.pay.domain.entity.PlatformBindCardDO;
import com.pay.domain.entity.PlatformBindGroupDO;
import com.pay.exception.PaymentException;
import com.pay.open.admin.dto.response.BindCardGroupResponse;
import com.pay.open.admin.dto.response.BindCardItemResponse;
import com.pay.open.admin.dto.response.BindGroupFlowDetailResponse;
import com.pay.open.admin.dto.response.BindGroupFlowResponse;
import com.pay.open.admin.dto.response.BindGroupResponse;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.pay.query.request.BindGroupFlowQueryCondition;
import com.pay.service.PlatformBindCardService;
import com.pay.service.PlatformBindGroupService;
import com.pay.service.PlatformBindOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BindMonitorAdminService {

    private static final String ACTIVE_STATUS = "ACTIVE";

    private final PlatformBindGroupService platformBindGroupService;
    private final PlatformBindOrderService platformBindOrderService;
    private final PlatformBindCardService platformBindCardService;
    private final AdminQueryMapper adminQueryMapper;

    public PageResult<BindGroupFlowResponse> pageGroupFlow(BindGroupFlowQuery query) {
        Page<?> page = PageHelper.startPage(query.getPage(), query.getPageSize());
        java.util.List<PlatformBindGroupDO> list =
                platformBindGroupService.selectByQuery(adminQueryMapper.toBindGroupFlowQueryCondition(query));
        return PageResult.of(page.getTotal(), page.getPageNum(), page.getPageSize(),
                adminQueryMapper.toBindGroupFlowResponseList(list));
    }

    public BindGroupFlowDetailResponse groupFlowDetail(String groupNo) {
        PlatformBindGroupDO group = platformBindGroupService.selectByGroupNo(groupNo)
                .orElseThrow(() -> new PaymentException("NOT_FOUND", "绑卡组不存在: " + groupNo));
        BindGroupFlowDetailResponse response = new BindGroupFlowDetailResponse();
        response.setGroupFlow(adminQueryMapper.toBindGroupFlowResponse(group));
        response.setGroup(toBindGroupResponse(group));
        response.setBindOrders(adminQueryMapper.toBindOrderResponseList(platformBindOrderService.selectByGroupNoOrderByRouteIndex(groupNo)));
        response.setCards(adminQueryMapper.toBindCardResponseList(platformBindCardService.selectByBindGroupNo(groupNo)));
        return response;
    }

    public PageResult<BindGroupResponse> pageGroup(BindGroupQuery query) {
        Page<?> page = PageHelper.startPage(query.getPage(), query.getPageSize());
        java.util.List<BindGroupResponse> list = platformBindGroupService.selectByQuery(toGroupFlowQueryCondition(query)).stream()
                .filter(item -> matchesGroupQuery(item, query))
                .map(this::toBindGroupResponse)
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), page.getPageNum(), page.getPageSize(),
                list);
    }

    public BindGroupResponse groupDetail(String groupNo) {
        PlatformBindGroupDO group = platformBindGroupService.selectByGroupNo(groupNo)
                .orElseThrow(() -> new PaymentException("NOT_FOUND", "绑卡组不存在: " + groupNo));
        return toBindGroupResponse(group);
    }

    public PageResult<BindCardGroupResponse> pageGroupedCards(BindGroupQuery query) {
        Page<?> page = PageHelper.startPage(query.getPage(), query.getPageSize());
        java.util.List<BindCardGroupResponse> list = queryGroupedCards(query);
        return PageResult.of(page.getTotal(), page.getPageNum(), page.getPageSize(),
                list);
    }

    private List<BindCardGroupResponse> queryGroupedCards(BindGroupQuery query) {
        List<PlatformBindGroupDO> groups = platformBindGroupService.selectByQuery(toGroupFlowQueryCondition(query)).stream()
                .filter(item -> matchesGroupQuery(item, query))
                .filter(item -> Objects.equals(ChannelResult.Status.SUCCESS, item.getStatus()))
                .collect(Collectors.toList());
        if (groups.isEmpty()) {
            return Collections.emptyList();
        }

        List<String> groupNos = groups.stream().map(PlatformBindGroupDO::getGroupNo).collect(Collectors.toList());
        Map<String, List<PlatformBindCardDO>> cardMap = platformBindCardService.selectByBindGroupNosAndStatus(groupNos, ACTIVE_STATUS)
                .stream()
                .collect(Collectors.groupingBy(PlatformBindCardDO::getBindGroupNo, LinkedHashMap::new, Collectors.toList()));

        return groups.stream()
                .map(group -> toBindCardGroupResponse(group, cardMap.getOrDefault(group.getGroupNo(), Collections.emptyList())))
                .filter(group -> !group.getCards().isEmpty())
                .collect(Collectors.toList());
    }

    private BindGroupFlowQueryCondition toGroupFlowQueryCondition(BindGroupQuery query) {
        BindGroupFlowQueryCondition condition = new BindGroupFlowQueryCondition();
        condition.setGroupNo(query.getGroupNo());
        condition.setUserId(query.getUserId());
        condition.setBeginTime(query.getBeginTime());
        condition.setEndTime(query.getEndTime());
        return condition;
    }

    private boolean matchesGroupQuery(PlatformBindGroupDO item, BindGroupQuery query) {
        if (query.getBankCardNoMask() != null && !query.getBankCardNoMask().isEmpty()) {
            if (item.getBankCardNoMask() == null || !item.getBankCardNoMask().contains(query.getBankCardNoMask())) {
                return false;
            }
        }
        if (query.getChannelCode() != null && !query.getChannelCode().isEmpty()) {
            String routeSnapshot = item.getRouteSnapshot();
            return routeSnapshot != null && Arrays.stream(routeSnapshot.split(","))
                    .anyMatch(code -> query.getChannelCode().equals(code == null ? null : code.trim()));
        }
        return true;
    }

    private BindGroupResponse toBindGroupResponse(PlatformBindGroupDO group) {
        BindGroupResponse response = adminQueryMapper.toBindGroupResponse(group);
        response.setGroupNo(group.getGroupNo());
        response.setChannelCodes(group.getRouteSnapshot());
        response.setCardCount(platformBindOrderService.selectByGroupNoOrderByRouteIndex(group.getGroupNo()).size());
        return response;
    }

    private BindCardGroupResponse toBindCardGroupResponse(PlatformBindGroupDO group, List<PlatformBindCardDO> cards) {
        BindCardGroupResponse response = new BindCardGroupResponse();
        response.setGroupNo(group.getGroupNo());
        response.setUserId(group.getUserId());
        response.setBankCardNoMask(group.getBankCardNoMask());
        response.setCardType(group.getCardType() == null ? null : com.pay.domain.enums.type.CardType.valueOf(group.getCardType()));
        response.setChannelCodes(group.getRouteSnapshot());
        response.setCardIds(cards.stream().map(PlatformBindCardDO::getId).map(String::valueOf).collect(Collectors.joining(",")));
        response.setCardCount(cards.size());
        response.setCreatedAt(group.getCreatedAt());
        response.setUpdatedAt(group.getUpdatedAt());
        response.setCards(cards.stream().map(this::toBindCardItemResponse).collect(Collectors.toList()));
        return response;
    }

    private BindCardItemResponse toBindCardItemResponse(PlatformBindCardDO card) {
        BindCardItemResponse response = new BindCardItemResponse();
        response.setId(card.getId());
        response.setUserId(card.getUserId());
        response.setBindGroupNo(card.getBindGroupNo());
        response.setChannelCode(card.getChannelCode());
        response.setBindOrderNo(card.getBindOrderNo());
        response.setBankCardNoMask(card.getBankCardNoMask());
        response.setUserName(card.getUserName());
        response.setMobile(card.getMobile());
        response.setBankName(card.getBankName());
        response.setCardType(card.getCardType() == null ? null : com.pay.domain.enums.type.CardType.valueOf(card.getCardType()));
        response.setPayTypeLabel(card.getPayTypeLabel());
        response.setStatus(card.getStatus());
        response.setBoundAt(card.getBoundAt());
        return response;
    }
}
