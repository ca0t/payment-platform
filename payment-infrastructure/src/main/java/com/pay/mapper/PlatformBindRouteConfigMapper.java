package com.pay.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pay.domain.entity.PlatformBindRouteConfigDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Optional;

@Mapper
public interface PlatformBindRouteConfigMapper extends BaseMapper<PlatformBindRouteConfigDO> {

    default Optional<PlatformBindRouteConfigDO> selectByChannelCode(String channelCode) {
        return Optional.ofNullable(selectById(channelCode));
    }

    List<PlatformBindRouteConfigDO> selectAllOrderBySort();

    Integer selectMaxSort();

    void updateByChannelCode(PlatformBindRouteConfigDO entity);
}
