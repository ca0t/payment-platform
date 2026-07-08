package com.pay.domain.enums.action;

/**
 * 绑卡流程中，前端下一步应执行的操作语义。
 * <p>
 * 前端不应自行从 status 推断行为，应直接依赖此字段驱动 UI 决策。
 * <ul>
 *   <li>{@link #REDIRECT}       — 跳转三方 H5 页面，地址在 redirectUrl 字段</li>
 *   <li>{@link #OAUTH}          — 跳转授权页面，地址在 redirectUrl 字段</li>
 *   <li>{@link #INPUT_CODE}     — 弹出短信验证码输入框，调用 confirmBind</li>
 *   <li>{@link #POLL}           — 无需页面动作，等待异步结果或继续查询</li>
 *   <li>{@link #SKIPPED}        — 当前通道已跳过，前端发起下一个通道</li>
 *   <li>{@link #INITIATE_NEXT}  — 当前通道已结束，前端发起下一个通道</li>
 *   <li>{@link #INITIATE_RETRY} — 当前通道失败，前端发起重试</li>
 *   <li>{@link #DONE}           — 整个绑卡组已终态，流程结束</li>
 * </ul>
 */
public enum BindNextAction {

    /** 跳转三方 H5 页面完成绑卡 */
    REDIRECT,

    /** 跳转授权页完成后续操作，无法区分具体授权类型时使用 */
    OAUTH,

    /** 弹出短信验证码输入框 */
    INPUT_CODE,

    /** 无需页面动作，等待异步结果或继续查询当前绑卡单。 */
    POLL,

    /** 当前通道已结束，前端应携带 groupNo + 下一个 channelCode 调用 initiateBind。 */
    INITIATE_NEXT,

    /** 当前通道因不支持等原因已跳过，前端应发起下一个通道。 */
    SKIPPED,

    /** 当前通道失败，前端应重新发起当前通道。 */
    INITIATE_RETRY,

    /** 整个绑卡组已完成，流程结束 */
    DONE,
}
