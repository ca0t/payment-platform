package com.pay.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.status.ChannelAdapterStatus;
import com.pay.domain.enums.type.ChannelAdapterSourceType;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 通道适配器定义 DO，维护适配器类型与展示名称的映射。
 */
@Data
@TableName("platform_channel_adapter")
public class PlatformChannelAdapterDO {

    /**
     * 适配器类型标识
     */
    @TableId(type = IdType.INPUT)
    private String adapterType;

    /**
     * 适配器名称
     */
    private String adapterName;

    /**
     * 适配器来源：MANUAL / PLUGIN
     */
    private ChannelAdapterSourceType sourceType;

    /**
     * 适配器实现类名
     */
    private String adapterClassName;

    /**
     * 插件 jar 文件名
     */
    private String jarFileName;

    /**
     * 插件 jar 文件路径
     */
    private String jarFilePath;

    /**
     * 插件版本
     */
    private String pluginVersion;

    /**
     * 插件 jar 指纹（SHA-256）
     */
    private String jarFingerprint;

    /**
     * 当前状态：LOADED / MISSING / MANUAL
     */
    private ChannelAdapterStatus status;

    /**
     * 最近一次扫描时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastScanAt;

    /**
     * 最近一次成功加载时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime loadedAt;

    /**
     * 最近一次错误信息
     */
    private String lastErrorMessage;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    /**
     * 运行时是否已在注册中心生效
     */
    @TableField(exist = false)
    private boolean registered;
}
