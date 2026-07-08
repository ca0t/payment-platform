package com.pay.plugin;

import lombok.Builder;
import lombok.Value;

/**
 * 插件卸载结果。
 * <p>用于反馈卸载动作是否成功及简要信息。</p>
 */
@Value
@Builder
public class PluginUnloadResult {
    /** 被卸载的适配器类型 */
    String adapterType;
    /** 所属 jar 文件名 */
    String jarFileName;
    /** 结果说明 */
    String message;
    /** 是否成功 */
    boolean success;
}
