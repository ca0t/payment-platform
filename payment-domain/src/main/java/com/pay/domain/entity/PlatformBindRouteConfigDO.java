package com.pay.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 绑卡路由配置 DO，定义绑卡通道的启用状态和执行顺序。
 */
@Data
@TableName("platform_bind_route_config")
public class PlatformBindRouteConfigDO {

    /**
     * 通道编码
     */
    @TableId(type = IdType.INPUT)
    private String channelCode;

    /**
     * 状态，1 表示启用
     */
    private Integer status;

    /**
     * 路由顺序，越小越靠前
     */
    private Integer sort;

    /**
     * 更新人
     */
    private String updatedBy;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
