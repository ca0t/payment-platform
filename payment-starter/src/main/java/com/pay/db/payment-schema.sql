create table if not exists platform_bill_payment_session
(
    biz_bill_no  varchar(64)                           not null comment '外部账单号',
    user_id      bigint                                not null comment '用户ID',
    total_amount bigint                                not null comment '账单总金额（分）',
    paid_amount  bigint      default 0                 not null comment '已付金额（分）',
    status       varchar(16) default 'PARTIAL'         not null comment 'PARTIAL/PAID',
    version      int         default 0                 not null comment '乐观锁版本号',
    created_at   datetime    default CURRENT_TIMESTAMP not null,
    updated_at   datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP,
    primary key (biz_bill_no)
)
    comment '账单支付会话（乐观锁）' collate = utf8mb4_unicode_ci;

create index idx_user_id
    on platform_bill_payment_session (user_id);

create table if not exists platform_bill_route_config
(
    id             bigint auto_increment
        primary key,
    bill_type      varchar(64)                        not null comment '账单类型',
    bill_type_desc varchar(256)                       null comment '账单类型描述',
    channel_code   varchar(32)                        not null comment '路由到的通道',
    sort           int      default 1                 not null,
    updated_by     varchar(32)                        null comment '操作人',
    updated_at     datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP,
    constraint uk_bill_type_channel
        unique (bill_type, channel_code)
)
    comment '账单路由配置' collate = utf8mb4_unicode_ci;

create index idx_bill_type
    on platform_bill_route_config (bill_type);

create index idx_bill_type_sort
    on platform_bill_route_config (bill_type, sort);

create table if not exists platform_bind_card
(
    id                bigint auto_increment
        primary key,
    user_id           bigint                                not null comment '用户ID',
    bind_group_no     varchar(32)                           null comment '所属绑卡组号',
    channel_code      varchar(32)                           not null comment '通道',
    bind_order_no     varchar(32)                           not null comment '来源绑卡订单',
    auth_code_enc     varchar(512)                          not null comment '协议号（加密）',
    bank_card_no_mask varchar(32)                           null comment '脱敏卡号',
    user_name         varchar(64)                           null comment '持卡人姓名',
    mobile            varchar(32)                           null comment '银行预留手机号',
    bank_name         varchar(64)                           null comment '银行名称',
    bank_code         varchar(128)                          null comment '银行编码',
    bank_card_code    varchar(64)                           null comment '银行卡编码',
    bank_card_cnaps   varchar(64)                           null comment '银联号',
    card_type         varchar(16)                           null comment 'DEBIT/CREDIT',
    pay_type_label    varchar(32)                           null comment '收银台展示名',
    status            varchar(16) default 'ACTIVE'          not null comment 'ACTIVE/DISABLED',
    bound_at          datetime    default CURRENT_TIMESTAMP not null comment '绑卡时间',
    constraint uk_user_bind
        unique (user_id, bind_order_no)
)
    comment '用户绑卡记录' collate = utf8mb4_unicode_ci;

create index idx_user_id
    on platform_bind_card (user_id);

create table if not exists platform_bind_group
(
    group_no              varchar(32)                           not null comment '绑卡组号（组主键）',
    user_id               bigint                                not null comment '用户ID',
    bank_card_no_enc      varchar(512)                          not null comment '银行卡号（加密）',
    bank_card_no_mask     varchar(32)                           null comment '脱敏卡号',
    bank_name             varchar(64)                           null comment '银行名称',
    bank_short_name       varchar(32)                           null comment '银行简称',
    bank_code_snapshot    json                                  null comment '绑卡前已验证的银行编码快照，按通道存储',
    mobile                varchar(32)                           null comment '预留手机号',
    user_name             varchar(64)                           null comment '持卡人姓名',
    id_card_no_enc        varchar(512)                          null comment '身份证号（加密）',
    card_type             varchar(16)                           null comment 'DEBIT/CREDIT',
    change_group_no       varchar(32)                           null comment '换绑来源组号',
    route_snapshot        varchar(1024)                         not null comment '规则快照，逗号分隔',
    total_channels        int         default 0                 not null comment '组内成员总数',
    tried_channels        int         default 0                 not null comment '已发起成员数',
    success_channels      int         default 0                 not null comment '成功成员数',
    current_bind_order_no varchar(32)                           null comment '当前处理中绑卡单',
    current_channel_code  varchar(32)                           null comment '当前处理通道',
    status                varchar(16) default 'INIT'            not null comment 'INIT/PROCESSING/WAIT_CONFIRM/SUCCESS/FAILED/PARTIAL_SUCCESS',
    fail_reason           text                                  null comment '失败原因',
    created_at            datetime    default CURRENT_TIMESTAMP not null,
    updated_at            datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP,
    primary key (group_no)
)
    comment '绑卡组' collate = utf8mb4_unicode_ci;

create index idx_user_id_created_at
    on platform_bind_group (user_id, created_at);

create table if not exists platform_bind_order
(
    bind_order_no     varchar(32)                           not null comment '绑卡订单号',
    biz_order_no      varchar(64)                           null comment '业务单号',
    user_id           bigint                                not null comment '用户ID',
    group_no          varchar(32)                           null comment '所属绑卡组号',
    channel_code      varchar(32)                           not null comment '通道',
    bind_mode         varchar(32)                           not null comment '绑卡模式',
    route_index       int                                   null comment '组内规则顺序',
    status            varchar(16) default 'INIT'            null comment 'INIT:初态,初始化
PROCESSING:中间态,处理中
SUCCESS:终态,明确成功
FAILED:终态,明确失败
',
    action            varchar(16) default 'NONE'            null comment 'REDIRECT:跳转三方
INPUT_CODE:弹出短信验证码输入框
OAUTH_WECHAT:跳转微信授权页面完成授权
OAUTH_ALIPAY:跳转支付宝授权页面完成授权
OAUTH:跳转授权页完成后续操作,无法区分具体授权类型时使用
POLL:等待异步回调或轮询查询
ADVANCE:当前通道已结束,调用 advanceGroup 推进下一通道
SKIP_OR_ADVANCE:当前通道仍在挂起，用户或系统决定放弃
DONE:整个绑卡组已完成，流程结束
',
    channel_trace_no  varchar(64)                           null comment '三方流水号',
    redirect_url      varchar(2048)                         null comment '跳转绑卡地址',
    scene_params      text                                  null comment '绑卡场景参数',
    bank_card_no_mask varchar(32)                           null comment '脱敏卡号',
    card_type         varchar(16)                           null comment 'DEBIT/CREDIT',
    auth_code         varchar(512)                          null comment '协议号（加密）',
    fail_reason       text                                  null comment '失败原因',
    created_at        datetime    default CURRENT_TIMESTAMP not null,
    updated_at        datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP,
    primary key (bind_order_no)
)
    comment '绑卡组成员' collate = utf8mb4_unicode_ci;

create index idx_biz_order_no
    on platform_bind_order (biz_order_no);

create index idx_channel_trace_no
    on platform_bind_order (channel_trace_no);

create index idx_user_id
    on platform_bind_order (user_id);

create table if not exists platform_bind_route_config
(
    channel_code varchar(32)                        not null comment '通道唯一标识',
    status       tinyint  default 1                 not null comment '1=启用 0=禁用',
    sort         int                                not null comment '顺序',
    updated_by   varchar(32)                        null comment '操作人',
    updated_at   datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP,
    primary key (channel_code)
)
    comment '绑卡路由配置' collate = utf8mb4_unicode_ci;

create table if not exists platform_channel_adapter
(
    adapter_type       varchar(32)                           not null comment '适配器唯一标识',
    adapter_name       varchar(64)                           not null comment '展示名称',
    updated_by         varchar(32)                           null comment '操作人',
    update_at          datetime    default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP,
    source_type        varchar(16) default 'MANUAL'          not null comment '来源：MANUAL/PLUGIN',
    adapter_class_name varchar(256)                          null comment '适配器实现类名',
    jar_file_name      varchar(256)                          null comment '插件 jar 文件名',
    jar_file_path      varchar(512)                          null comment '插件 jar 文件完整路径',
    plugin_version     varchar(64)                           null comment '插件版本',
    jar_fingerprint    varchar(64)                           null comment '插件 jar 指纹（SHA-256）',
    status             varchar(16) default 'MANUAL'          not null comment '状态：MANUAL/LOADED/MISSING',
    last_scan_at       datetime                              null comment '最近一次扫描时间',
    loaded_at          datetime                              null comment '最近一次加载成功时间',
    last_error_message varchar(512)                          null comment '最近一次错误信息',
    created_at         datetime    default CURRENT_TIMESTAMP not null,
    updated_at         datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP,
    primary key (adapter_type)
)
    comment '通道适配器';

create table if not exists platform_channel_config
(
    channel_code         varchar(32)                          not null comment '通道唯一标识',
    channel_name         varchar(64)                          not null comment '展示名称',
    adapter_type         varchar(32)                          null comment '适配器类型，如 XINGYUN、WECHAT、ALIPAY',
    api_url              varchar(256)                         not null comment '三方接口地址',
    bind_callback_url    varchar(256)                         null comment '绑卡回调地址',
    payout_callback_url  varchar(256)                         null comment '代付回调地址',
    pay_callback_url     varchar(256)                         null comment '支付回调地址',
    refund_callback_url  varchar(256)                         null comment '退款回调地址',
    sign_scheme          varchar(16)                          not null comment 'RSA/MD5/CERT_SSL/HMAC_SHA256',
    status               tinyint    default 1                 not null comment '1=启用 0=禁用',
    support_bind         tinyint(1) default 1                 null comment '是否支持绑卡',
    support_payout       tinyint(1) default 0                 not null comment '是否支持代付',
    support_pay          tinyint(1) default 0                 not null comment '是否支持支付',
    support_refund       tinyint(1) default 1                 not null comment '是否支持退款',
    support_unbind       tinyint(1) default 0                 not null comment '是否支持解绑卡',
    support_cancel       tinyint(1) default 0                 not null comment '是否支持取消支付',
    callback_timeout_sec int        default 300               not null comment '回调超时秒数',
    bind_modes           varchar(256)                         null comment '绑卡模式，逗号分隔',
    payout_modes         varchar(255)                         null comment '代付模式，逗号分隔',
    pay_modes            varchar(256)                         null comment '支付模式，逗号分隔',
    refund_modes         varchar(255)                         null comment '退款模式，逗号分隔',
    result_modes         varchar(128)                         null comment 'SYNC,CALLBACK,QUERY',
    merchant_id          varchar(64)                          null comment '商户号',
    app_id               varchar(64)                          null comment '应用ID/AppID',
    secret_key           text                                 null comment '商户密钥',
    public_key           text                                 null comment '验签公钥',
    private_key_enc      text                                 null comment 'AES-256加密私钥',
    md5_secret_enc       text                                 null comment 'MD5密钥（加密）',
    cert_private_path    text                                 null comment 'SSL私钥证书地址',
    cert_public_path     text                                 null comment 'SSL公钥证书地址',
    cert_password        text                                 null comment 'SSL证书密码',
    extra_config         json                                 null comment '通道扩展参数',
    created_at           datetime   default CURRENT_TIMESTAMP not null,
    updated_at           datetime   default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP,
    primary key (channel_code)
)
    comment '通道基础配置' collate = utf8mb4_unicode_ci;

create table if not exists platform_channel_supported_bank
(
    id              bigint auto_increment comment '主键'
        primary key,
    channel_code    varchar(32)                           not null comment '通道标识',
    bank_name       varchar(64)                           not null comment '银行名称',
    bank_code       varchar(32)                           not null comment '银行编码',
    bank_short_name varchar(32)                           not null comment '银行简称，如 ICBC',
    bank_card_code  varchar(64)                           null comment '银行卡编码',
    bank_card_cnaps varchar(64)                           null comment '银联号',
    support_type    varchar(16) default 'SUPPORTED'       not null comment '名单类型：SUPPORTED=支持，UNSUPPORTED=不支持',
    status          tinyint     default 1                 not null comment '1=启用 0=禁用',
    remark          varchar(256)                          null comment '备注',
    updated_by      varchar(32)                           null comment '操作人',
    created_at      datetime    default CURRENT_TIMESTAMP not null comment '创建时间',
    updated_at      datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    constraint uk_channel_bank_code
        unique (channel_code, bank_code)
)
    comment '通道支持银行配置' collate = utf8mb4_unicode_ci;

create index idx_channel_bank_name
    on platform_channel_supported_bank (channel_code, bank_name);

create index idx_channel_bank_short_name
    on platform_channel_supported_bank (channel_code, bank_short_name);

create index idx_channel_status
    on platform_channel_supported_bank (channel_code, status);

create table if not exists platform_compensation_task
(
    task_id          varchar(32)                           not null comment '任务ID',
    biz_no           varchar(64)                           not null comment '关联业务单号',
    op_type          varchar(16)                           not null comment 'PAY/BIND/PAYOUT/REFUND',
    channel_code     varchar(32)                           not null comment '通道',
    channel_trace_no varchar(64)                           not null comment '三方流水号',
    next_query_time  datetime                              not null comment '下次查询时间',
    retry_count      int         default 0                 not null comment '已重试次数',
    max_retry        int         default 10                not null comment '最大重试次数',
    status           varchar(16) default 'PENDING'         not null comment 'PENDING/DONE/EXHAUSTED',
    created_at       datetime    default CURRENT_TIMESTAMP not null,
    updated_at       datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP,
    primary key (task_id)
)
    comment '补偿任务队列' collate = utf8mb4_unicode_ci;

create index idx_biz_no
    on platform_compensation_task (biz_no);

create index idx_next_query_status
    on platform_compensation_task (next_query_time, status);

create table if not exists platform_deduct_rule_config
(
    channel_code         varchar(32)                          not null comment '支付通道',
    daily_limit          int                                  null comment '单笔账单日可扣款次数',
    daily_fail_limit     int                                  null comment '单笔账单日扣款失败最大次数',
    monthly_limit        int                                  null comment '单笔账单月可扣款次数',
    monthly_fail_limit   int                                  null comment '单笔账单月扣款失败最大次数',
    support_force_deduct tinyint(1) default 0                 not null comment '是否支持强制扣款',
    updated_by           varchar(32)                          null comment '操作人',
    updated_at           datetime   default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP,
    primary key (channel_code)
)
    comment '通道代扣规则配置' collate = utf8mb4_unicode_ci;

create table if not exists platform_idempotent_record
(
    idempotent_key varchar(128)                       not null comment 'op_type:channel_trace_no',
    biz_no         varchar(64)                        null comment '关联业务单号',
    created_at     datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    primary key (idempotent_key)
)
    comment '幂等记录（Redis为一级缓存，TTL 7天）' collate = utf8mb4_unicode_ci;

create index idx_created_at
    on platform_idempotent_record (created_at);

create table if not exists platform_op_log
(
    id               bigint auto_increment comment '自增主键',
    biz_no           varchar(64)                              null comment '关联业务单号（pay_no/bind_order_no/refund_no/payout_no）',
    op_type          varchar(16)                              not null comment '操作类型：BIND_INIT/BIND_CONFIRM/BIND_QUERY/BIND_CALLBACK / PAY_INIT/PAY_CONFIRM/PAY_QUERY/PAY_CALLBACK / REFUND_INIT/REFUND_QUERY/REFUND_CALLBACK / PAYOUT_INIT/PAYOUT_QUERY/PAYOUT_CALLBACK',
    channel_code     varchar(32)                              null comment '通道标识（路由确定后才有）',
    req_source       varchar(16)                              not null comment '请求来源：BUSINESS（业务方调用）/ CHANNEL（三方回调）/ SCHEDULER（补偿调度）',
    biz_request      text                                     null comment '业务方原始入参 JSON（脱敏后）',
    channel_request  text                                     null comment '发往三方的请求参数 JSON（签名前明文，脱敏后）',
    channel_response text                                     null comment '三方返回的原始响应 JSON',
    result_status    varchar(16)                              null comment '处理结果：SUCCESS/FAILED/PENDING/NEED_CONFIRM/REDIRECT',
    fail_code        varchar(128)                             null comment '失败码（标准化后）',
    fail_msg         text                                     null comment '失败描述',
    duration_ms      int                                      null comment '三方接口耗时（毫秒），回调/调度场景为 null',
    trace_id         varchar(64)                              null comment '链路追踪 ID（MDC/SkyWalking/OpenTelemetry）',
    operator         varchar(64)                              null comment '操作人（管理后台人工操作时记录，自动操作为 null）',
    server_ip        varchar(32)                              null comment '处理节点 IP（多节点排查用）',
    created_at       datetime(3) default CURRENT_TIMESTAMP(3) not null comment '毫秒级时间戳',
    primary key (id, created_at)
)
    comment '操作全流水日志（排查/审计/对账）' collate = utf8mb4_unicode_ci partition by range (to_days(`created_at`)) (
    partition p202603 values less than (740072),
    partition p202604 values less than (740102),
    partition p202605 values less than (740133),
    partition pmax values less than (MAXVALUE)
    );

create index idx_biz_no
    on platform_op_log (biz_no);

create index idx_channel_code
    on platform_op_log (channel_code, created_at);

create index idx_op_type_time
    on platform_op_log (op_type, created_at);

create index idx_trace_id
    on platform_op_log (trace_id);

create table if not exists platform_pay_order
(
    id               bigint auto_increment
        primary key,
    pay_no           varchar(32)                           null comment '支付流水号',
    biz_bill_no      varchar(64)                           not null comment '账单号',
    biz_pay_no       varchar(64)                           null comment '宿主侧本次支付动作唯一号',
    biz_order_no     varchar(64)                           not null comment '业务单号',
    this_amount      bigint                                not null comment '本次金额（分）',
    channel_code     varchar(32)                           not null comment '通道',
    pay_mode         varchar(32)                           null comment '支付模式：SMS_PAY/DIRECT_PAY/ALIPAY_REDIRECT/WECHAT_PAY/OFFLINE_FULFILLMENT',
    pay_source       varchar(64) default 'USER_ACTIVE_PAY' not null comment '支付来源：USER_ACTIVE_PAY/MANUAL_DEDUCT/MANUAL_BATCH_DEDUCT/SYSTEM_AUTO_DEDUCT/OFFLINE_FULFILLMENT',
    user_card_id     bigint                                null comment '绑卡ID',
    user_id          bigint                                null comment '用户ID',
    operator_user_id varchar(64)                           null comment '操作人ID',
    remark           varchar(256)                          null comment '备注',
    status           varchar(16) default 'INIT'            null comment 'INIT:初态,初始化
PROCESSING:中间态,处理中
SUCCESS:终态,明确成功
FAILED:终态,明确失败
',
    has_refund       tinyint(1)  default 0                 not null comment '是否退款成功过',
    action           varchar(16) default 'NONE'            null comment 'REDIRECT:跳转三方
NONE:无需额外动作，流程已结束
POLL:等待异步回调或轮询查询
INPUT_CODE:输入短信验证码后继续支付
REDIRECT:跳转收银台或三方页面
',
    force_deduct     tinyint(1)  default 0                 not null comment '是否强制扣款',
    channel_trace_no varchar(64)                           null comment '三方流水号',
    redirect_url     varchar(1024)                         null comment '跳转支付地址',
    scene_params     text                                  null comment '支付场景参数',
    notify_url       varchar(512)                          null comment '回调地址',
    expired_at       datetime                              null comment '超时关闭时间',
    paid_at          datetime                              null comment '支付成功时间',
    fail_code        varchar(128)                          null comment '失败码',
    fail_msg         text                                  null comment '失败描述',
    created_at       datetime    default CURRENT_TIMESTAMP not null,
    updated_at       datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP
)
    comment '支付流水记录' collate = utf8mb4_unicode_ci;

create index idx_biz_bill_no
    on platform_pay_order (biz_bill_no);

create index idx_biz_order_no
    on platform_pay_order (biz_order_no);

create index idx_biz_pay_no
    on platform_pay_order (biz_pay_no);

create index idx_channel_code
    on platform_pay_order (channel_code);

create index idx_channel_trace_no
    on platform_pay_order (channel_trace_no);

create index idx_pay_order_pay_no
    on platform_pay_order (pay_no);

create index idx_status_expired_at
    on platform_pay_order (status, expired_at);

create index idx_user_id
    on platform_pay_order (user_id);

create table if not exists platform_payout_config
(
    config_key   varchar(32)                        not null comment '固定值 GLOBAL_PAYOUT',
    channel_code varchar(32)                        not null comment '打款通道',
    updated_by   varchar(32)                        null comment '操作人',
    updated_at   datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP,
    primary key (config_key)
)
    comment '全局代付通道配置' collate = utf8mb4_unicode_ci;

create table if not exists platform_payout_order
(
    payout_no        varchar(32)                           not null comment '代付流水号',
    biz_order_no     varchar(64)                           not null comment '业务代付单号',
    attempt_no       int                                   not null comment '重试尝试序号，从1开始',
    user_id          bigint                                not null comment '收款用户',
    bank_card_id     bigint                                not null comment '打款银行卡ID',
    bank_card_no_enc varchar(512)                          not null comment '银行卡号（加密）',
    amount           bigint                                not null comment '金额（分）',
    channel_code     varchar(32)                           not null comment '通道',
    status           varchar(16) default 'INIT'            null comment 'INIT:初态,初始化
PROCESSING:中间态,处理中
SUCCESS:终态,明确成功
FAILED:终态,明确失败
',
    action           varchar(16) default 'NONE'            null comment 'REDIRECT:跳转三方
NONE:无需额外动作，流程已结束
POLL:等待异步回调或轮询查询
',
    channel_trace_no varchar(64)                           null comment '三方流水号',
    settled_at       datetime                              null comment '到账时间',
    fail_code        varchar(32)                           null comment '失败码',
    fail_msg         text                                  null comment '失败描述',
    created_at       datetime    default CURRENT_TIMESTAMP not null,
    updated_at       datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP,
    primary key (payout_no),
    constraint uk_biz_order_attempt_no
        unique (biz_order_no, attempt_no)
)
    comment '代付订单' collate = utf8mb4_unicode_ci;

create index idx_channel_trace_no
    on platform_payout_order (channel_trace_no);

create table if not exists platform_plugin_scan_history
(
    id                   bigint auto_increment comment '主键'
        primary key,
    scan_batch_no        varchar(64)                        not null comment '扫描批次号',
    plugin_dir           varchar(512)                       not null comment '插件目录',
    scanned_jar_count    int      default 0                 not null comment '扫描的 jar 数量',
    loaded_adapter_count int      default 0                 not null comment '新增加载 adapter 数量',
    skipped_jar_count    int      default 0                 not null comment '跳过 jar 数量',
    failed_jar_count     int      default 0                 not null comment '失败 jar 数量',
    status               varchar(16)                        not null comment 'SUCCESS/PARTIAL/FAILED',
    message              varchar(512)                       null comment '扫描摘要',
    detail_log           text                               null comment '详细日志',
    duration_ms          int                                null comment '耗时毫秒',
    scanned_at           datetime                           not null comment '扫描时间',
    created_at           datetime default CURRENT_TIMESTAMP not null
)
    comment '插件扫描历史' collate = utf8mb4_unicode_ci;

create index idx_scan_batch_no
    on platform_plugin_scan_history (scan_batch_no);

create index idx_status_scanned_at
    on platform_plugin_scan_history (status, scanned_at);

create table if not exists platform_refund_order
(
    refund_no        varchar(32)                           not null comment '退款流水号',
    pay_no           varchar(32)                           not null comment '原支付流水号',
    refund_amount    bigint                                not null comment '退款金额（分）',
    channel_code     varchar(32)                           not null comment '通道',
    status           varchar(16) default 'INIT'            null comment 'INIT:初态,初始化
PROCESSING:中间态,处理中
SUCCESS:终态,明确成功
FAILED:终态,明确失败
',
    action           varchar(16) default 'NONE'            null comment 'REDIRECT:跳转三方
NONE:无需额外动作，流程已结束
POLL:等待异步回调或轮询查询
',
    channel_trace_no varchar(64)                           null comment '三方退款流水号',
    refund_reason    text                                  null comment '退款原因',
    created_at       datetime    default CURRENT_TIMESTAMP not null,
    updated_at       datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP,
    primary key (refund_no)
)
    comment '退款订单' collate = utf8mb4_unicode_ci;

create index idx_channel_trace_no
    on platform_refund_order (channel_trace_no);

create index idx_pay_no
    on platform_refund_order (pay_no);

create table if not exists platform_result_inbox
(
    event_id         varchar(32)                           not null comment '结果事件ID',
    source_type      varchar(32)                           not null comment 'CALLBACK/COMPENSATION_QUERY',
    source_key       varchar(128)                          not null comment '来源唯一键',
    source_ref       varchar(64)                           null comment '来源引用，如 taskId/logId',
    op_type          varchar(16)                           null comment 'PAY/BIND/PAYOUT/REFUND',
    channel_code     varchar(32)                           not null comment '通道编码',
    channel_trace_no varchar(64)                           null comment '渠道流水号',
    biz_no           varchar(64)                           null comment '业务单号',
    result_status    varchar(16)                           not null comment 'SUCCESS/FAILED/PENDING/NEED_CONFIRM/REDIRECT',
    payload_json     text                                  not null comment '标准化结果 JSON',
    dedupe_key       varchar(160)                          not null comment '去重键',
    consume_status   varchar(16) default 'NEW'             not null comment 'NEW/PROCESSING/RETRY/DONE/DEAD',
    available_at     datetime    default CURRENT_TIMESTAMP not null comment '最早消费时间',
    retry_count      int         default 0                 not null comment '消费重试次数',
    max_retry        int         default 20                not null comment '最大消费重试次数',
    claimed_by       varchar(64)                           null comment '抢占消费者',
    claim_until      datetime                              null comment '抢占过期时间',
    last_error       varchar(512)                          null comment '最后一次异常',
    created_at       datetime    default CURRENT_TIMESTAMP not null,
    updated_at       datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP,
    primary key (event_id),
    constraint uk_dedupe_key
        unique (dedupe_key)
)
    comment '结果收件箱' collate = utf8mb4_unicode_ci;

create index idx_biz_no
    on platform_result_inbox (biz_no);

create index idx_channel_trace_no
    on platform_result_inbox (channel_trace_no);

create index idx_consume_status_time
    on platform_result_inbox (consume_status, available_at);
