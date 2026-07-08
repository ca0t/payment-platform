package com.pay.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pay.domain.entity.PlatformBindOrderDO;
import com.pay.query.request.BindOrderQueryCondition;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface PlatformBindOrderMapper extends BaseMapper<PlatformBindOrderDO> {
	default Optional<PlatformBindOrderDO> selectByBindOrderNo(String bindOrderNo) {
		return Optional.ofNullable(selectById(bindOrderNo));
	}

	// 根据三方流水号查询（自定义，需在 XML 中定义）
	default Optional<PlatformBindOrderDO> selectByChannelTraceNo(String channelTraceNo) {
		return Optional.ofNullable(selectByChannelTraceNoNullable(channelTraceNo));
	}

	PlatformBindOrderDO selectByChannelTraceNoNullable(@Param("channelTraceNo") String channelTraceNo);

	List<PlatformBindOrderDO> selectByGroupNoOrderByRouteIndex(@Param("groupNo") String groupNo);

	// 自定义更新（带终态保护，需在 XML 中定义）
	int updateStatusAndTraceNo(@Param("bindOrderNo") String bindOrderNo,
	                           @Param("status") String status,
	                           @Param("nextAction") String nextAction,
	                           @Param("channelTraceNo") String channelTraceNo,
	                           @Param("redirectUrl") String redirectUrl,
	                           @Param("sceneParams") String sceneParams);

	int updateToSuccess(@Param("bindOrderNo") String bindOrderNo,
	                    @Param("authCode") String authCode,
	                    @Param("channelTraceNo") String channelTraceNo,
	                    @Param("redirectUrl") String redirectUrl,
	                    @Param("sceneParams") String sceneParams);

	int updateToFailed(@Param("bindOrderNo") String bindOrderNo,
	                   @Param("failReason") String failReason,
	                   @Param("redirectUrl") String redirectUrl,
	                   @Param("sceneParams") String sceneParams);

	int updateToSkipped(@Param("bindOrderNo") String bindOrderNo,
	                    @Param("skipReason") String skipReason);

	int forceFailByGroupNos(@Param("groupNos") List<String> groupNos,
	                        @Param("failReason") String failReason);

	List<PlatformBindOrderDO> selectByQuery(@Param("q") BindOrderQueryCondition query);
}
