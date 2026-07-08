package com.pay.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pay.domain.entity.PlatformBillRouteConfigDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PlatformBillRouteConfigMapper extends BaseMapper<PlatformBillRouteConfigDO> {
	List<PlatformBillRouteConfigDO> selectAllOrderByBillType();

	List<PlatformBillRouteConfigDO> selectByBillType(@Param("billType") String billType);

	PlatformBillRouteConfigDO selectByBillTypeAndChannelCode(@Param("billType") String billType,
	                                                         @Param("channelCode") String channelCode);

	void deleteByBillType(@Param("billType") String billType);
}
