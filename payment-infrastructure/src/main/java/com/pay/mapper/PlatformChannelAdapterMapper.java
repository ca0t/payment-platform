package com.pay.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pay.domain.entity.PlatformChannelAdapterDO;
import com.pay.domain.enums.type.ChannelAdapterSourceType;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Mapper
public interface PlatformChannelAdapterMapper extends BaseMapper<PlatformChannelAdapterDO> {
    default Optional<PlatformChannelAdapterDO> selectByAdapterType(String adapterType) {
        return Optional.ofNullable(selectById(adapterType));
    }

    default List<PlatformChannelAdapterDO> selectBySourceType(ChannelAdapterSourceType sourceType) {
        return selectList(new LambdaQueryWrapper<PlatformChannelAdapterDO>()
                .eq(PlatformChannelAdapterDO::getSourceType, sourceType));
    }

    default List<PlatformChannelAdapterDO> selectByAdapterTypes(Collection<String> adapterTypes) {
        if (adapterTypes == null || adapterTypes.isEmpty()) {
            return Collections.emptyList();
        }
        return selectList(new LambdaQueryWrapper<PlatformChannelAdapterDO>()
                .in(PlatformChannelAdapterDO::getAdapterType, adapterTypes));
    }
}
