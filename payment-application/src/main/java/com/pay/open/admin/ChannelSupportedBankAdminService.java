package com.pay.open.admin;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.pay.admin.dto.request.ChannelSupportBankQuery;
import com.pay.admin.dto.request.ChannelSupportBankRequest;
import com.pay.domain.entity.PlatformChannelSupportedBankDO;
import com.pay.exception.PaymentException;
import com.pay.open.admin.dto.PageResult;
import com.pay.open.admin.dto.response.ChannelSupportBankResponse;
import com.pay.query.request.ChannelSupportBankQueryCondition;
import com.pay.service.PlatformChannelSupportedBankService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChannelSupportedBankAdminService {

    private static final String SUPPORTED = "SUPPORTED";
    private static final String UNSUPPORTED = "UNSUPPORTED";

    private final PlatformChannelSupportedBankService platformChannelSupportedBankService;

    public PageResult<ChannelSupportBankResponse> pageQuery(ChannelSupportBankQuery query) {
        String channelCode = StringUtils.trimToNull(query.getChannelCode());
        if (StringUtils.isBlank(channelCode)) {
            return PageResult.of(0, Math.max(query.getPage(), 1), query.getPageSize(), Collections.emptyList());
        }

        ChannelSupportBankQueryCondition condition = new ChannelSupportBankQueryCondition();
        condition.setChannelCode(channelCode);
        condition.setKeyword(StringUtils.trimToNull(query.getKeyword()));

        Page<?> page = PageHelper.startPage(query.getPage(), query.getPageSize());
        List<PlatformChannelSupportedBankDO> list = platformChannelSupportedBankService.selectByQuery(condition);
        return PageResult.of(page.getTotal(), page.getPageNum(), page.getPageSize(), list.stream()
                .map(this::toResponse)
                .collect(Collectors.toList()));
    }

    @Transactional
    public void create(ChannelSupportBankRequest req) {
        PlatformChannelSupportedBankDO entity = toEntity(req, new PlatformChannelSupportedBankDO());
        if (entity.getStatus() == null) {
            entity.setStatus(1);
        }
        platformChannelSupportedBankService.save(entity);
    }

    @Transactional
    public void update(Long id, ChannelSupportBankRequest req) {
        PlatformChannelSupportedBankDO existing = platformChannelSupportedBankService.getById(id);
        if (existing == null) {
            throw new PaymentException("NOT_FOUND", "通道支持银行不存在: " + id);
        }

        PlatformChannelSupportedBankDO duplicate = platformChannelSupportedBankService
                .selectByChannelCodeAndBankCode(required(req.getChannelCode(), "通道标识不能为空"),
                        required(req.getBankCode(), "银行编码不能为空"))
                .orElse(null);
        if (duplicate != null && !Objects.equals(duplicate.getId(), id)) {
            throw new PaymentException("DUPLICATE", "银行编码已存在: " + req.getBankCode());
        }

        PlatformChannelSupportedBankDO entity = toEntity(req, existing);
        entity.setId(id);
        platformChannelSupportedBankService.updateByIdSelective(entity);
    }

    @Transactional
    public void enable(Long id) {
        updateStatus(id, 1);
    }

    @Transactional
    public void disable(Long id) {
        updateStatus(id, 0);
    }

    private void updateStatus(Long id, int status) {
        PlatformChannelSupportedBankDO entity = platformChannelSupportedBankService.getById(id);
        if (entity == null) {
            throw new PaymentException("NOT_FOUND", "通道支持银行不存在: " + id);
        }
        entity.setStatus(status);
        platformChannelSupportedBankService.updateByIdSelective(entity);
    }

    private PlatformChannelSupportedBankDO toEntity(ChannelSupportBankRequest req, PlatformChannelSupportedBankDO entity) {
        entity.setChannelCode(required(req.getChannelCode(), "通道标识不能为空"));
        entity.setBankName(required(req.getBankName(), "银行名称不能为空"));
        entity.setBankCode(required(req.getBankCode(), "银行编码不能为空"));
        entity.setBankShortName(StringUtils.upperCase(required(req.getBankShortName(), "银行简称不能为空")));
        entity.setBankCardCode(StringUtils.trimToNull(req.getBankCardCode()));
        entity.setBankCardCnaps(StringUtils.trimToNull(req.getBankCardCnaps()));
        entity.setSupportType(normalizeSupportType(req.getSupportType()));
        entity.setStatus(req.getStatus() == null ? entity.getStatus() : req.getStatus());
        entity.setRemark(StringUtils.trimToNull(req.getRemark()));
        entity.setUpdatedBy(StringUtils.trimToNull(req.getUpdatedBy()));
        return entity;
    }

    private ChannelSupportBankResponse toResponse(PlatformChannelSupportedBankDO entity) {
        ChannelSupportBankResponse response = new ChannelSupportBankResponse();
        response.setId(entity.getId());
        response.setChannelCode(entity.getChannelCode());
        response.setBankName(entity.getBankName());
        response.setBankCode(entity.getBankCode());
        response.setBankShortName(entity.getBankShortName());
        response.setBankCardCode(entity.getBankCardCode());
        response.setBankCardCnaps(entity.getBankCardCnaps());
        response.setSupportType(entity.getSupportType());
        response.setStatus(entity.getStatus());
        response.setRemark(entity.getRemark());
        response.setUpdatedBy(entity.getUpdatedBy());
        response.setCreatedAt(entity.getCreatedAt());
        response.setUpdatedAt(entity.getUpdatedAt());
        return response;
    }

    private String required(String value, String message) {
        String normalized = StringUtils.trimToNull(value);
        if (normalized == null) {
            throw new PaymentException("INVALID_PARAM", message);
        }
        return normalized;
    }

    private String normalizeSupportType(String value) {
        String normalized = StringUtils.trimToNull(value);
        if (normalized == null) {
            return SUPPORTED;
        }
        String upper = StringUtils.upperCase(normalized);
        if (!SUPPORTED.equals(upper) && !UNSUPPORTED.equals(upper)) {
            throw new PaymentException("INVALID_PARAM", "名单类型仅支持 SUPPORTED 或 UNSUPPORTED");
        }
        return upper;
    }
}
