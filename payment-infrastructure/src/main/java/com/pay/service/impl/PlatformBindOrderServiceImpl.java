package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.domain.entity.PlatformBindOrderDO;
import com.pay.mapper.PlatformBindOrderMapper;
import com.pay.service.PlatformBindOrderService;
import com.pay.query.request.BindOrderQueryCondition;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PlatformBindOrderServiceImpl
		extends ServiceImpl<PlatformBindOrderMapper, PlatformBindOrderDO>
		implements PlatformBindOrderService {

	@Override
	public PlatformBindOrderDO selectByChannelTraceNoNullable(@Param("channelTraceNo") String channelTraceNo) {
		return baseMapper.selectByChannelTraceNoNullable(channelTraceNo);
	}

	@Override
	public List<PlatformBindOrderDO> selectByGroupNoOrderByRouteIndex(@Param("groupNo") String groupNo) {
		return baseMapper.selectByGroupNoOrderByRouteIndex(groupNo);
	}

	@Override
	public int updateStatusAndTraceNo(@Param("bindOrderNo") String bindOrderNo,
	                                  @Param("status") String status,
	                                  @Param("nextAction") String nextAction,
	                                  @Param("channelTraceNo") String channelTraceNo,
	                                  @Param("redirectUrl") String redirectUrl,
	                                  @Param("sceneParams") String sceneParams) {
		return baseMapper.updateStatusAndTraceNo(bindOrderNo, status, nextAction, channelTraceNo, redirectUrl, sceneParams);
	}

	@Override
	public int updateToSuccess(@Param("bindOrderNo") String bindOrderNo,
	                           @Param("authCode") String authCode,
	                           @Param("channelTraceNo") String channelTraceNo,
	                           @Param("redirectUrl") String redirectUrl,
	                           @Param("sceneParams") String sceneParams) {
		return baseMapper.updateToSuccess(bindOrderNo, authCode, channelTraceNo, redirectUrl, sceneParams);
	}

	@Override
	public int updateToFailed(@Param("bindOrderNo") String bindOrderNo,
	                          @Param("failReason") String failReason,
	                          @Param("redirectUrl") String redirectUrl,
	                          @Param("sceneParams") String sceneParams) {
		return baseMapper.updateToFailed(bindOrderNo, failReason, redirectUrl, sceneParams);
	}

	@Override
	public int updateToSkipped(@Param("bindOrderNo") String bindOrderNo,
	                           @Param("skipReason") String skipReason) {
		return baseMapper.updateToSkipped(bindOrderNo, skipReason);
	}

	@Override
	public int forceFailByGroupNos(@Param("groupNos") List<String> groupNos,
	                               @Param("failReason") String failReason) {
		return baseMapper.forceFailByGroupNos(groupNos, failReason);
	}

	@Override
	public List<PlatformBindOrderDO> selectByQuery(@Param("q") BindOrderQueryCondition query) {
		return baseMapper.selectByQuery(query);
	}
}
