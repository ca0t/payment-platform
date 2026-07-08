package com.pay.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pay.domain.entity.PlatformDeductRuleConfigDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface PlatformDeductRuleConfigMapper extends BaseMapper<PlatformDeductRuleConfigDO> {
    List<PlatformDeductRuleConfigDO> selectAllOrderByChannelCode();

    default Optional<PlatformDeductRuleConfigDO> selectByChannelCode(String channelCode) {
        return Optional.ofNullable(selectById(channelCode));
    }

    int deleteByChannelCode(@Param("channelCode") String channelCode);
}
