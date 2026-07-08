package com.pay.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pay.channel.ChannelResult;
import com.pay.domain.entity.PlatformBindGroupDO;
import com.pay.query.request.BindGroupFlowQueryCondition;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface PlatformBindGroupMapper extends BaseMapper<PlatformBindGroupDO> {

    default Optional<PlatformBindGroupDO> selectByGroupNo(String groupNo) {
        return Optional.ofNullable(selectById(groupNo));
    }

    List<PlatformBindGroupDO> selectByQuery(@Param("q") BindGroupFlowQueryCondition query);

    default Optional<PlatformBindGroupDO> selectLatestByUserIdAndStatus(Long userId, ChannelResult.Status status) {
        return Optional.ofNullable(selectLatestByUserIdAndStatusNullable(userId, status));
    }

    PlatformBindGroupDO selectLatestByUserIdAndStatusNullable(@Param("userId") Long userId,
                                                              @Param("status") ChannelResult.Status status);

    List<PlatformBindGroupDO> selectProcessingGroupsByCreateParams(@Param("userId") Long userId,
                                                                   @Param("bankCardNoEnc") String bankCardNoEnc,
                                                                   @Param("routeSnapshot") String routeSnapshot,
                                                                   @Param("bankCodeSnapshot") String bankCodeSnapshot);

    PlatformBindGroupDO selectReplaceableGroups(@Param("userId") Long userId,
                                                      @Param("changeGroupNo") String changeGroupNo);

    int invalidateByGroupNos(@Param("groupNos") List<String> groupNos,
                             @Param("failReason") String failReason);
}
