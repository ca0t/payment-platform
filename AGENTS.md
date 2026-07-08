# payment-platform

支付中台多模块项目，基于 Java 8 + Spring Boot 2.7.18，采用 **DDD 四层架构 + 通道适配器插件化** 设计，为上层业务系统提供统一的绑卡、支付、退款、代付等核心支付能力，屏蔽三方支付通道的私有协议差异。

## 模块说明

```
payment-platform (pom)
 ├── payment-domain          领域层 — 核心模型、SPI、枚举
 ├── payment-infrastructure  基础设施层 — MyBatis Mapper、工具类
 ├── payment-application     应用层 — 服务编排、API、调度器
 ├── payment-starter         启动器 — AutoConfiguration、插件加载器、管理后台
 ├── payment-demo-host       演示宿主应用
 └── channel-adapter (pom)   通道适配器汇总（20 个通道插件，暂不开源）
      ├── channel-adapter-alipay     支付宝（app、js、生活号、小程序）
      ├── channel-adapter-wechat     微信（app、js、公众号、h5、小程序）
      ├── channel-adapter-bill99     快钱支付
      ├── channel-adapter-cncp       中金支付
      ├── channel-adapter-fengwin    风赢支付
      ├── channel-adapter-fuiou      富有支付
      ├── channel-adapter-guangpei   江西广培数科
      ├── channel-adapter-heepay     汇付宝支付
      ├── channel-adapter-kftv1      快付通
      ├── channel-adapter-lee        乐银支付
      ├── channel-adapter-offline    线下通道
      ├── channel-adapter-pingan     平安银行（原生）
      ├── channel-adapter-rlhj       融联汇聚
      ├── channel-adapter-rongbao    融宝
      ├── channel-adapter-sdj        盛迪嘉（原生）
      ├── channel-adapter-sftv1      盛付通
      ├── channel-adapter-soa        索拉卡支付（原生）
      ├── channel-adapter-sumpay     统统付
      ├── channel-adapter-xingyun    星云支付
      └── channel-adapter-yongchuan  永川公证支付
```

依赖方向：`starter → application → infrastructure → domain`。各通道适配器以 `provided` 依赖 `infrastructure` 和 `domain`，运行时由 `payment-starter` 通过 SPI 动态扫描加载。

## 架构分层

### Domain（领域层）— `payment-domain`

| 组件 | 职责 |
|------|------|
| `PaymentChannelAdapter` | 通道适配器 SPI 接口，定义绑卡/支付/退款/代付/回调解析 5 类操作的统一契约，所有方法均有 default 实现（返回不可用），通道按需覆写 |
| `ChannelRegistry` | 通道注册中心，运行时维护 `adapterType → Adapter` 和 `channelCode → Config` 两张表，支持热插拔和基于能力的查询 |
| `ChannelResult` | 统一通道返回结果，使用 `Status`(PROCESSING/SUCCESS/FAILED) + `Action`(POLL/REDIRECT/INPUT_CODE 等) 二维状态模型 |
| `ChannelCapability` | 通道能力声明，路由引擎据此自动匹配支付/绑卡模式 |
| `PayRequest / BindRequest / RefundRequest / PayoutRequest` | 通道操作入参，Builder 模式构建 |
| `PlatformChannelConfig` | 通道运行时配置 POJO，包含商户鉴权密钥、API 地址、能力开关、扩展参数等，支持热加载 |
| Domain Entities | `PlatformPayOrderDO`、`PlatformRefundOrderDO`、`PlatformBindOrderDO`、`PlatformBindCardDO`、`PlatformPayoutOrderDO` 等 |
| Enums | `PayMode`(DIRECT_PAY/SMS_PAY/WECHAT_PAY/ALIPAY_REDIRECT)、`BindMode`(SMS_VERIFY/REDIRECT_H5/OAUTH)、`OpType`、各状态枚举 |

### Infrastructure（基础设施层）— `payment-infrastructure`

| 组件 | 职责 |
|------|------|
| MyBatis-Plus Mappers | 每个 DO 对应一个 Mapper，提供 CRUD 和定制查询 |
| 查询条件 | `PayOrderQueryCondition`、`RefundOrderQueryCondition` 等，支持分页和复合过滤 |
| Admin DTO | 后台管理的请求/响应数据传输对象 |
| `PlatformIdempotentService` | Redis 幂等服务，基于幂等 key 防重复提交 |
| `PlatformOpLogService` | 操作日志服务，记录业务请求和通道响应的完整链路 |
| `PlatformOrderNoGenerator` | 分布式流水号生成器 |
| `PlatformAesUtil` | AES-256 敏感字段加解密 |
| `PlatformChannelConfigHolder` | 通道配置的内存持有者 |

### Application（应用层）— `payment-application`

核心业务服务：

| 服务 | 职责 |
|------|------|
| `PlatformPaymentService` | 支付主流程编排：发起支付 → 通道路由 → 幂等校验 → 调用 Adapter → 状态机处理 → 副作用执行 |
| `PlatformBindService` | 绑卡服务：绑卡组(Group)管理、多通道依次发起、SMS/H5/OAuth 模式支持、解绑 |
| `PlatformRefundService` | 退款服务：行锁防并发、金额累计校验、部分退款 |
| `PlatformPayoutService` | 代付服务（打款到银行卡）：全局代付通道配置、重试校验 |

通用支撑服务：

| 服务 | 职责 |
|------|------|
| `PlatformResultProcessor` | **状态机引擎**：根据 ChannelResult 驱动订单状态流转，所有状态变更必经此处，收口终态幂等 |
| `PlatformResultSideEffectService` | **副作用执行器**：按状态机结果注册补偿任务、累计已付金额、发送业务通知、收口补偿 |
| `PlatformCompensationService` | **补偿任务管理**：指数退避重试（30s/60s/2m/5m/10m/30m/1h）、最大 10 次后标记 EXHAUSTED |
| `PlatformResultInboxService` | **结果入箱**：回调/补偿结果统一入队，SHA-256 去重，租约领取消费，死信队列 |
| `PlatformResultNotificationService` | **结果通知**：事务提交后异步通知业务方 |
| `PlatformSessionAccumulateService` | **账单累计**：@Retryable 注解保证累计操作的可靠性 |
| `PlatformBaseService` | **服务基类**：提供 `execute()` 模板方法，统一捕获异常和记录通道响应日志 |

路由引擎：

| 组件 | 职责 |
|------|------|
| `PlatformPaymentRouter` | 支付路由：根据 billType 查路由配置 → 查代扣规则（日/月次数限制）→ 解析支付模式，支持强制扣款 |

命令模式：每个业务操作封装为 Command 对象 — `InitiatePayCmd`、`ConfirmPayCmd`、`CancelPayCmd`、`CreateBindGroupCmd`、`InitiateBindCmd`、`ConfirmBindCmd`、`InitiateRefundCmd`、`InitiatePayoutCmd` 等，返回统一的 Result 对象。

对外能力按包职责拆分：
- `open/command/*` — 命令入口，包含 `pay`、`bind`、`refund`、`payout`、`merchant` 等写操作 API，以及 `CompensationResultListener`、`PlatformResultListener`
- `open/api/*` — 查询与配置类开放接口，包含支付单、退款单、代付单、绑卡、路由、通道、幂等、结果入箱、插件扫描历史等 API
- `open/admin/*` — 管理后台应用服务，负责后台分页查询、DTO 转换和管理端组合编排
- `open/legacy/*` — 兼容旧接口的遗留开放层，按 `bind`、`order`、`route` 归档

应用服务按业务域分包：
- `service/pay`、`service/bind`、`service/refund`、`service/payout`、`service/merchant` — 各业务主流程与命令/结果对象
- `service/result`、`service/process`、`service/callback`、`service/inbox`、`service/compensation`、`service/session`、`service/support` — 状态推进、结果处理、回调入箱、补偿、账单累计与通用支撑
- `router`、`scheduler`、`plugin`、`util` — 路由、调度、插件协同和辅助工具

调度器：

| 调度器 | 周期 | 职责 |
|--------|------|------|
| `PlatformCompensationScheduler` | 每 30 秒 | 扫描到期补偿任务 → 调用 Adapter 查询接口 → 结果入箱 → 状态机推进 |
| `PlatformPayExpiryScheduler` | 定时 | 关闭超时未确认的支付单 |
| `PlatformResultInboxConsumerScheduler` | 定时 | 消费结果入箱事件 |

管理后台：14 个 REST Controller，路径 `/payment-admin/**`，提供订单查询、绑卡管理、通道配置、路由管理、补偿管理、交易测试等后台功能。

### Starter（启动器）— `payment-starter`

| 组件 | 职责 |
|------|------|
| `PaymentAutoConfiguration` | Spring Boot 自动配置入口，`@ComponentScan("com.pay")`，按 `payment.enabled=true` 条件加载 |
| `PaymentProperties` | 配置绑定：AES 密钥、幂等 TTL、补偿参数、结果入箱、管理后台、数据库 DDL、插件目录 |
| `PaymentMapperConfig` | 独立 SqlSessionFactory，只扫 `com.pay.mapper`，与宿主 Mapper 隔离 |
| `PaymentDdlRunner` | 自动建表执行器（`payment.db.auto-ddl=true` 时启用） |
| `PluginAdapterLoader` | 插件加载器：JAR 指纹扫描、SPI 热加载/卸载、`ApplicationReadyEvent` 触发 |

## 核心业务流程

### 支付流程

```
发起支付 → 幂等校验(Redis) → 路由决策 → 账单会话创建 → 创建支付流水
  → 调用 Adapter.initiatePay()
    → PROCESSING：状态机处理 → 副作用（补偿注册/累计/通知）
    → SUCCESS/FAILED：直接处理结果 → 副作用执行
```

支付模式：
- **DIRECT_PAY**：直接扣款，立即返回成功/失败（5 分钟超时）
- **SMS_PAY**：需短信验证码确认（5 分钟超时），`confirmPay` 提交验证码
- **WECHAT_PAY / ALIPAY_REDIRECT**：跳转/唤起客户端（5 分钟超时），异步回调通知

防重复设计：
- Redis 幂等 key（`pay:{bizBillNo}`），成功后保留、失败后清除
- 同一账单下短信未确认的支付单在重新发起时自动取消

### 绑卡流程

```
创建绑卡组(记录路由快照) → 按通道依次发起 → 调用 Adapter.initiateBind()
  → SMS 模式：confirmBind 提交验证码
  → H5/OAuth 模式：前端跳转三方页面
  → queryBind / 回调 → 成功持久化 / 失败重试下一通道
```

绑卡组机制：
- 一次绑卡流程对应一个绑卡组，记录绑卡路由快照
- 前端按顺序调用 `initiateBind` 逐个通道尝试
- 同一通道失败可重试；不可恢复错误进入下一通道
- 绑卡成功后支持换绑，自动作废旧卡

### 退款流程

```
initiateRefund
  → SELECT FOR UPDATE 锁住原支付行
  → 校验支付单已成功
  → 防重复：存在进行中退款单则拒绝
  → 金额校验：已退金额 + 本次退款 ≤ 支付金额
  → 创建退款单 → 调用 Adapter.initiateRefund()
  → 状态机处理 → 补偿注册
```

支持部分退款，不修改原支付单金额，通过累加已退金额做约束。

### 代付流程

```
initiatePayout
  → 查全局代付通道配置
  → 校验通道支持代付
  → 取绑卡信息（卡号、银行名、户名）
  → 创建代付单 → 调用 Adapter.initiatePayout()
  → 失败后以相同 bizOrderNo 重试
```

### 补偿兜底

```
CompensationScheduler（30s 间隔）
  → 查询到期 PENDING 补偿任务
  → claimForQuery（CAS 乐观锁）
  → 根据 OpType 调对应 query 接口
  → 结果入箱 → 消费 → 状态机推进 → 副作用收口
```

### 回调处理

```
三方通道回调 → SHA-256(sourceKey) 去重 → 结果入箱
  → ResultInboxConsumer 消费 → 状态机推进 → 副作用执行
```

## 架构模式

| 模式 | 应用位置 |
|------|----------|
| **分层架构 (DDD)** | domain/infrastructure/application/starter 四层，严格依赖倒置 |
| **插件化架构** | 通道适配器以 SPI 方式热加载，打包为 shaded JAR 放入 plugins 目录 |
| **命令模式** | 每个业务操作封装为 Cmd 对象，入参结构化 |
| **状态机** | `PlatformResultProcessor` 统一管理状态流转，业务代码不直接改状态 |
| **路由模式** | `PlatformPaymentRouter` 将"选通道"和"选模式"解耦 |
| **结果入箱** | 回调/补偿结果统一入队，去重、租约领取、重试、死信队列 |
| **补偿重试** | 指数退避 + 最大次数限制 + EXHAUSTED 告警 |
| **模板方法** | `PlatformBaseService.execute()` 统一通道调用和日志记录 |
| **防腐层 (ACL)** | `PaymentChannelAdapter` 隔离三方通道的私有协议 |
| **幂等设计** | Redis 幂等 key + 行锁 SELECT FOR UPDATE + SHA-256 去重 三重保障 |
| **Spring Boot Starter** | 零配置接入，自动建表，独立 SqlSessionFactory |

## 技术栈

| 技术 | 版本 |
|------|------|
| Java | 8 |
| Spring Boot | 2.7.18 |
| MyBatis-Plus | 3.5.4 |
| MySQL | 8.3.0 |
| Redisson | 3.27.2 |
| Lombok + MapStruct | 编译期注解处理 |
| FastJSON2 | 2.0.51 |
| PageHelper | 2.1.0 |
| Maven | flatten + shade 插件 |

## 版本号注意事项

项目统一版本号由根目录 [pom.xml](pom.xml):24 的 `revision` 控制，当前工程模块默认跟随这个版本。

`channel-adapter` 下的各子模块还维护了各自独立的 `<version>`，发布通道插件时需要分别确认：

- 根项目 `revision`
- 对应通道子模块自己的 `<version>`

两者是各自独立维护的版本号，不要求保持一致。需要保证的是本次发布涉及到的模块版本已经按实际变更更新，管理端读取到的插件 `Implementation-Version` 与插件本次发布版本一致。

插件版本能否被管理端识别，和插件是否能在宿主中正常加载是两回事：

- 中台管理端显示的插件版本取自插件 jar 清单中的 `Implementation-Version`，通常对应插件子模块自己的 `<version>`
- `Implementation-Version` 虽然用的是 `${project.version}`，但在具体子模块构建时会解析成该子模块自己的版本；这个字段只用于版本展示，不代表中台与插件一定兼容
- 插件能否被中台加载，取决于插件编译时依赖的 `payment-starter`、`payment-domain`、`payment-infrastructure` 接口是否与当前中台兼容
- 插件即使自己的版本号能被正确识别，只要它依赖的是另一套不兼容的中台接口版本，仍然可能在加载阶段或运行阶段失败

例如：中台项目是 `1.0.0`，插件自己的版本是 `1.2.0`，但它是基于平台 `1.5.0` 的公共接口编译出来的；这时管理端通常仍会显示插件版本 `1.2.0`，但不能据此判断插件一定可用，仍需以接口代码兼容性为准。

## 发布约束

项目代码有更新时，必须先更新版本号，再执行 deploy。其他依赖这个项目的工程，只有升级到新版本后才能使用对应变更。

常用命令使用 `mvnd`：

```bash
mvnd clean deploy -DskipTests
```

## channel-adapter 子模块使用注意事项

`channel-adapter` 不是普通业务模块集合，它的子模块会被打成独立插件 jar，并由 `payment-starter` 在插件目录中按 SPI 动态扫描加载。

### 现有机制

- 插件默认扫描目录来自 [PaymentProperties.java](payment-starter/src/main/java/com/pay/config/PaymentProperties.java):80 的 `payment.plugin.dir`，默认值是 `plugins`
- 加载器通过 [PluginAdapterLoader.java](payment-starter/src/main/java/com/pay/plugin/PluginAdapterLoader.java):61 扫描 `META-INF/services/com.pay.adapter.PaymentChannelAdapter`
- `channel-adapter` 父模块在 verify 阶段会把子模块 jar 复制到 `项目根目录下的/plugins文件夹中`
- 插件版本来自 jar 清单中的 `Implementation-Version`，由 [channel-adapter/pom.xml](channel-adapter/pom.xml):119 和 [channel-adapter/pom.xml](channel-adapter/pom.xml):166 写入。

### 新增或修改子模块时要注意

- 子模块必须实现 `com.pay.adapter.PaymentChannelAdapter`
- 子模块必须提供 `src/main/resources/META-INF/services/com.pay.adapter.PaymentChannelAdapter`
- 新增通道时，要在 [channel-adapter/pom.xml](channel-adapter/pom.xml):21 的 `<modules>` 中补充模块声明
- 子模块要保留 `maven-shade-plugin`，否则插件 jar 的依赖打包不完整
- 不要把通道实现直接作为普通依赖接入宿主，宿主侧依赖的是插件扫描结果
- 变更适配器实现后，要更新对应插件子模块版本并重新部署

### 使用建议

- 联调时先打包或发布 `channel-adapter` 相关子模块，再确认插件 jar 已进入插件目录
- 宿主升级后，如果插件接口或公共模型有变更，要同步升级对应通道插件版本并重新部署
- 两个目录名里存在 `channel-adapater-*` 拼写，新增模块时要保持和实际目录、artifactId 一致，避免模块路径和制品名不匹配

## 构建

```bash
mvnd clean install -DskipTests
```

## 关键文件索引

核心接口与模型：
- [PaymentChannelAdapter.java](payment-domain/src/main/java/com/pay/adapter/PaymentChannelAdapter.java) — 通道适配器 SPI
- [ChannelRegistry.java](payment-domain/src/main/java/com/pay/adapter/ChannelRegistry.java) — 通道注册中心
- [ChannelResult.java](payment-domain/src/main/java/com/pay/channel/ChannelResult.java) — 统一结果模型
- [PlatformChannelConfig.java](payment-domain/src/main/java/com/pay/config/PlatformChannelConfig.java) — 通道配置 POJO

核心服务：
- [PlatformPaymentService.java](payment-application/src/main/java/com/pay/service/pay/PlatformPaymentService.java) — 支付服务
- [PlatformBindService.java](payment-application/src/main/java/com/pay/service/bind/PlatformBindService.java) — 绑卡服务
- [PlatformRefundService.java](payment-application/src/main/java/com/pay/service/refund/PlatformRefundService.java) — 退款服务
- [PlatformPayoutService.java](payment-application/src/main/java/com/pay/service/payout/PlatformPayoutService.java) — 代付服务
- [PlatformResultProcessor.java](payment-application/src/main/java/com/pay/service/result/PlatformResultProcessor.java) — 状态机引擎
- [PlatformResultSideEffectService.java](payment-application/src/main/java/com/pay/service/result/PlatformResultSideEffectService.java) — 副作用执行器
- [PlatformCompensationService.java](payment-application/src/main/java/com/pay/service/compensation/PlatformCompensationService.java) — 补偿任务管理
- [PlatformResultInboxService.java](payment-application/src/main/java/com/pay/service/inbox/PlatformResultInboxService.java) — 结果入箱服务

路由与调度：
- [PlatformPaymentRouter.java](payment-application/src/main/java/com/pay/router/PlatformPaymentRouter.java) — 路由引擎
- [PlatformCompensationScheduler.java](payment-application/src/main/java/com/pay/scheduler/PlatformCompensationScheduler.java) — 补偿调度器

启动器与配置：
- [PaymentAutoConfiguration.java](payment-starter/src/main/java/com/pay/config/PaymentAutoConfiguration.java) — 自动配置入口
- [PaymentProperties.java](payment-starter/src/main/java/com/pay/config/PaymentProperties.java) — 配置绑定
- [PluginAdapterLoader.java](payment-starter/src/main/java/com/pay/plugin/PluginAdapterLoader.java) — 插件加载器

## Agent skills

### 问题追踪

Issue 以本地 markdown 文件形式存储在 `.scratch/<feature-slug>/` 目录下。详见 `docs/agents/issue-tracker.md`。

### 分类标签

使用五个规范分类角色，采用默认标签名。详见 `docs/agents/triage-labels.md`。

### 领域文档

单一上下文布局 — `CONTEXT.md` + `docs/adr/` 位于仓库根目录。详见 `docs/agents/domain.md`。
