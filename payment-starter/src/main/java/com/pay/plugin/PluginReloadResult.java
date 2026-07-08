package com.pay.plugin;

import lombok.Builder;
import lombok.Value;

/**
 * 插件重新加载结果。
 * <p>包括是否发生热更新、装载的适配器数量等关键信息。</p>
 */
@Value
@Builder
public class PluginReloadResult {
    /** 触发重新加载的适配器类型 */
    String adapterType;
    /** 所属 jar 文件名 */
    String jarFileName;
    /** jar 指纹（通常为 SHA-256） */
    String jarFingerprint;
    /** 实际成功装载的适配器数量 */
    int loadedAdapterCount;
    /** true 表示运行时已存在，且本次为热更新 */
    boolean hotUpdated;
    /** 结果说明 */
    String message;
    /** 是否成功 */
    boolean success;
}
