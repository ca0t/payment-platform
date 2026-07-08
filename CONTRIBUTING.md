# Contributing

## 开发前约定

- 使用 Java 8 开发和构建。
- Maven 命令统一使用 `mvnd`。
- 不提交 `target/`、`plugins/`、IDE 配置和其他构建产物。
- 根目录版本号由 `pom.xml` 中的 `revision` 统一控制，发布前先更新版本号再执行发布。

## 项目结构

- `payment-domain`：领域模型、领域服务接口、适配器接口定义
- `payment-infrastructure`：持久化、缓存、通用基础能力
- `payment-application`：开放接口、应用服务、路由调度与后台编排
- `payment-starter`：自动装配、插件加载、管理后台
- `payment-demo-host`：演示宿主和本地启动入口
- `channel-adapter`：通道插件父模块及各通道实现

## application 分层约定

- `com.pay.open.command`：对外写操作入口，负责命令对象收口、参数校验和调用应用服务，按 `pay`、`bind`、`refund`、`payout`、`merchant` 分包。
- `com.pay.open.api`：对外查询与配置接口，负责 DTO 转换和查询能力开放，覆盖订单、绑卡、通道、路由、幂等、结果入箱等场景。
- `com.pay.open.admin`：后台管理场景编排层，复用 `open.api` 与 `service` 能力，补充分页查询、后台 DTO 转换和管理端组合查询。
- `com.pay.open.legacy`：旧开放接口兼容层，仅承接历史兼容，不新增核心能力。
- `com.pay.service`：中台核心应用服务层，按 `pay`、`bind`、`refund`、`payout`、`merchant`、`result`、`compensation`、`inbox`、`callback`、`session`、`support` 等子包沉淀业务规则。
- 新增后台能力时，优先复用已有 `open.api` 或 `service`，避免在 `open.admin` 重复实现交易规则。
- 新增对外接口时，开放层只做接口适配，核心流程放在 `service` 层。
- 修改中台流程时，同步检查对应 `open.command`、`open.api`、`open.admin` 和 `open.legacy` 的兼容性与返回结构。

## 开发流程

- 新需求或修复问题时，优先确认影响的模块边界，避免只改调用点不改公共接口或插件实现。
- 修改公共接口、领域模型、Starter 加载逻辑时，同步检查相关通道插件是否需要适配。
- 新增通道插件时，在 `channel-adapter/pom.xml` 的 `<modules>` 中注册模块。
- 插件模块需要实现 `com.pay.adapter.PaymentChannelAdapter`，并提供 `META-INF/services/com.pay.adapter.PaymentChannelAdapter`。
- `channel-adapter` 子模块会作为独立插件 jar 被宿主动态加载，不按普通业务依赖接入宿主。

## 构建与校验

全量构建：

```bash
mvnd clean install -DskipTests
```

仅编译校验：

```bash
mvnd clean compile -DskipTests
```

运行演示宿主：

```bash
mvnd -pl payment-demo-host -am spring-boot:run
```

构建通道插件后，父模块会在构建阶段把插件 jar 复制到项目根目录的 `plugins/` 目录，联调前确认目标插件已经更新。

## 版本与发布

- 平台版本跟随根项目 `revision`。
- `channel-adapter` 下各插件子模块维护自己的 `<version>`。
- 发布涉及平台模块时，更新 `revision`。
- 发布涉及插件模块时，更新对应子模块版本，并确认插件清单中的 `Implementation-Version` 与本次发布版本一致。
- 插件版本可被识别不代表一定兼容，仍要确认其依赖的公共接口版本与当前平台一致，具体查看 [README](README.md)

## 提交规范

- 提交前至少执行一次编译校验命令。
- 提交信息使用清晰的动词短语，说明本次改动目的。
- 单次提交尽量聚焦一个问题或一组强相关变更。
- 不混入无关格式化、无关重命名和临时调试代码。

## 文档更新

以下场景需要同步更新文档：

- 模块职责变化
- 插件加载方式变化
- 构建、发布或版本规则变化
- 本地启动方式变化
