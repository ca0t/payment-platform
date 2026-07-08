package com.pay.open.admin;

import com.pay.open.admin.dto.PageResult;
import com.pay.open.admin.convert.AdminQueryMapper;
import com.pay.admin.dto.request.OpLogQuery;
import com.pay.exception.PaymentException;
import com.pay.open.admin.dto.response.OpLogResponse;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.pay.service.PlatformOpLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OpLogAdminService {

    private final PlatformOpLogService platformOpLogService;
    private final AdminQueryMapper adminQueryMapper;

    public PageResult<OpLogResponse> pageQuery(OpLogQuery query) {
        Page<?> page = PageHelper.startPage(query.getPage(), query.getPageSize());
        java.util.List<com.pay.domain.entity.PlatformOpLogDO> list =
                platformOpLogService.selectByQuery(adminQueryMapper.toOpLogQueryCondition(query));
        return PageResult.of(page.getTotal(), page.getPageNum(), page.getPageSize(),
                adminQueryMapper.toOpLogResponseList(list));
    }

    public OpLogResponse detail(Long id) {
        com.pay.domain.entity.PlatformOpLogDO log = platformOpLogService.getById(id);
        if (log == null) {
            throw new PaymentException("NOT_FOUND", "业务日志不存在: " + id);
        }
        return adminQueryMapper.toOpLogResponse(log);
    }
}
