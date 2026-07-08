package com.pay.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.pay.domain.entity.PlatformBillRouteConfigDO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface PlatformBillRouteConfigService extends IService<PlatformBillRouteConfigDO> {
	List<PlatformBillRouteConfigDO> selectAllOrderByBillType();

	List<PlatformBillRouteConfigDO> selectByBillType(@Param("billType") String billType);

	PlatformBillRouteConfigDO selectByBillTypeAndChannelCode(@Param("billType") String billType,
	                                                         @Param("channelCode") String channelCode);

	void deleteByBillType(@Param("billType") String billType);
}
