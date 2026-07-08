package com.pay.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.pay.channel.ChannelResult;
import com.pay.domain.entity.PlatformBindGroupDO;
import com.pay.mapper.PlatformBindGroupMapper;
import com.pay.service.PlatformBindGroupService;
import com.pay.query.request.BindGroupFlowQueryCondition;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PlatformBindGroupServiceImpl
		extends ServiceImpl<PlatformBindGroupMapper, PlatformBindGroupDO>
		implements PlatformBindGroupService {

	@Override
	public List<PlatformBindGroupDO> selectByQuery(@Param("q") BindGroupFlowQueryCondition query) {
		return baseMapper.selectByQuery(query);
	}

	@Override
	public PlatformBindGroupDO selectLatestByUserIdAndStatusNullable(@Param("userId") Long userId,
	                                                                 @Param("status") ChannelResult.Status status) {
		return baseMapper.selectLatestByUserIdAndStatusNullable(userId, status);
	}

	@Override
	public List<PlatformBindGroupDO> selectProcessingGroupsByCreateParams(@Param("userId") Long userId,
	                                                                      @Param("bankCardNoEnc") String bankCardNoEnc,
	                                                                      @Param("routeSnapshot") String routeSnapshot,
	                                                                      @Param("bankCodeSnapshot") String bankCodeSnapshot) {
		return baseMapper.selectProcessingGroupsByCreateParams(userId, bankCardNoEnc, routeSnapshot, bankCodeSnapshot);
	}

	@Override
	public PlatformBindGroupDO selectReplaceableGroups(@Param("userId") Long userId,
	                                                   @Param("changeGroupNo") String changeGroupNo) {
		return baseMapper.selectReplaceableGroups(userId, changeGroupNo);
	}

	@Override
	public int invalidateByGroupNos(@Param("groupNos") List<String> groupNos,
	                                @Param("failReason") String failReason) {
		return baseMapper.invalidateByGroupNos(groupNos, failReason);
	}
}
