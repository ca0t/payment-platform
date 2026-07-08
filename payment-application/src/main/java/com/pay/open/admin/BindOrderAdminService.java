package com.pay.open.admin;

import com.pay.open.admin.dto.PageResult;
import com.pay.open.admin.convert.AdminQueryMapper;
import com.pay.admin.dto.request.BindOrderQuery;
import com.pay.exception.PaymentException;
import com.pay.open.admin.dto.response.BindOrderResponse;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.pay.service.PlatformBindOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BindOrderAdminService {

    private final PlatformBindOrderService platformBindOrderService;
    private final AdminQueryMapper adminQueryMapper;

    public PageResult<BindOrderResponse> pageQuery(BindOrderQuery query) {
        Page<?> page = PageHelper.startPage(query.getPage(), query.getPageSize());
        java.util.List<com.pay.domain.entity.PlatformBindOrderDO> list =
                platformBindOrderService.selectByQuery(adminQueryMapper.toBindOrderQueryCondition(query));
        return PageResult.of(page.getTotal(), page.getPageNum(), page.getPageSize(),
                adminQueryMapper.toBindOrderResponseList(list));
    }

    public BindOrderResponse detail(String bindOrderNo) {
        return adminQueryMapper.toBindOrderResponse(platformBindOrderService.selectByBindOrderNo(bindOrderNo)
                .orElseThrow(() -> new PaymentException("NOT_FOUND", "绑卡记录不存在: " + bindOrderNo)));
    }
}
