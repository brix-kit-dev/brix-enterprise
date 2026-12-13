# RFC-020：错误类别、各自答的状态和命令里的处置（Draft）

> **文档类型**：RFC（根蓝图 Minor 修订的提案，按根 §12.2"新增向后兼容 Capability/Manifest/红线"一行：把 L2A 自 3.3.0 起已有的错误类别写进根，插件面的方法签名不变）
> **状态**：已批准（2026-12-11，architecture-committee、security、SRE，决定记录 `user-authorization:2026-12-11:rfc-020`；起草时定的四处写法照草稿）。负责人 2026-12-10 按推荐批准标准链路收尾方案 §10.181 的 D239～D245，本 RFC 按 D244 起草，写的是第 35 项的建议（§10.175 第 6 项）。条款已并入根蓝图 v3.6.0 的 ERROR-018、ERROR-019，2026-12-12 生效（标准链路收尾方案 §10.189）；按 §4，代码不用为本文改。§4 列的偏差（平台两个模块经 `EndpointHandlingException` 自己写状态），连同 37h-1 盘点时发现的企业仓 app-tenant，原由豁免 EX-2026-020 覆盖，已在单向门队列第 39 项改完（标准链路收尾方案 §10.199～§10.202），EX-2026-020 随 39f 移除（§10.203）；只剩旧平台登录、TOTP 登录和 setup 三组端点，并进豁免 EX-2026-002，随身份认证 M1 切片 4 删除。本文是决策背景，**不指导施工**，施工依据是 ACTIVE 根蓝图
> **起草日期**：2026-12-11
> **依据基线**：runtime-shell 3.5.0（ACTIVE 根蓝图）；identity-auth 1.1.1、frontend 1.2.3、multi-tenant 5.1.5、super-admin 5.0.1（ACTIVE）
> **来源**：[标准链路收尾方案](../v3.3.0-运行壳-标准链路收尾-设计方案.md) §11.1 单向门队列第 37 项（§10.181，D244）；第 35 项的 RFC 建议（§10.175 第 6 项）；第 35、38 项给 L2A 的码定类别的记录（§10.175～§10.178）
> **拟修订**：根蓝图 §4.6 加两条：`BRX-RS-ERROR-018`（错误类别）、`BRX-RS-ERROR-019`（按类别回答）；附录 A 的 ERROR 组加一个 gate；RFC-019 新加的裁决记录 `BRX-RS-GOVERNANCE-029` 加三行。与 [RFC-019](RFC-019-运行壳-载荷的写法、发布时校验与大小上限（Draft）.md) 同批发布根 3.6.0，Minor，`compatibilityEpoch` 保持 1；四份专项只改继承的根版本，同 RFC-019 §3

本文沿用根蓝图的 RFC 2119 关键词约定。

---

## 0. 结论

1. 根 3.5.0 的 MESSAGE-030 第 2 项按类别判命令的拒绝（`INVALID`、`DENIED`、`NOT_FOUND`、`CONFLICT`），§4.6 却没有类别这个集合，也没写每个类别答什么状态、命令以它结束时怎样处置。类别只在 L2A 的 `ErrorCategory`（3.3.0 起）和本方案的记录里：
   - 第 35 项加了 `ABORTED`（35a），给持久化的 13 个码明写类别（35b）；
   - 第 38 项给命令、查询、通知和策略审计的 23 个码明写类别（38a），三个码按记下的原因细分 5xx（38b）；
   - 第 37 项给事件的 8 个码和 `command.payload_too_large` 定了类别（37b、37d）。

   这些改动都不用经根级审批。
2. 本 RFC 在 §4.6 加两条：
   - ERROR-018 定错误类别：
     - 八个类别，各自的含义、HTTP 状态和命令的处置；
     - L2A 的每个码显式声明类别，插件的码里调用方能引起的也要声明，没有声明的按 `INTERNAL`；
     - 码的类别是它语义的一部分，改类别属于改变语义（ERROR-012）；
     - 加类别要经根级 RFC。
   - ERROR-019 定怎样回答：
     - Capability 和 Handler 的 `BrixException` 按类别答状态；
     - `INTERNAL` 的码按错误目录写明的原因可改答 503 或 504，只在 5xx 之内；
     - Dispatcher 自己的拒绝照 MANIFEST-022。
3. 本 RFC 只把现状写进根。两仓的代码已经这样做（§1.2），插件面的方法签名、答的状态和命令的处置都不变，不用施工。
4. 起草时发现一条现行偏差：brix 平台的两个模块经 3.0.10 的 `EndpointHandlingException` 自己写 HTTP 状态和大写的码，不经类别（§1.2 末）。
   - 以后改它，调用方要跟着改，所以按插线板规则排到单向门队列第 39 项；
   - 本 RFC 不改它。
5. 建议与 RFC-019 同批发布根 3.6.0（Minor，`compatibilityEpoch` 保持 1）。四份专项只改继承的根版本，各出一个补丁版：identity-auth 1.1.2、frontend 1.2.4、multi-tenant 5.1.6、super-admin 5.0.2（§3）。

---

## 1. 背景

### 1.1 现行条款

| 文档 | 条款 | 现文（摘） |
|---|---|---|
| 根 3.5.0 | §4.6 | "本基线唯一错误模型为 **unchecked exception + 稳定错误码**"；`BrixException` 只有 `errorCode()` 和 `safeParameters()`，没有类别 |
| 根 3.5.0 | ERROR-007 | "所有 Capability 的预期失败 MUST 使用 `BrixException` 的稳定子类" |
| 根 3.5.0 | ERROR-010 | "L2B MUST 将未预期的 `RuntimeException` 映射为 `platform.unknown`，内部保留 cause/stack，跨插件或公网边界 MUST NOT 泄露原始堆栈、内部类名和敏感消息" |
| 根 3.5.0 | ERROR-012 | "错误码目录 MUST 是版本化契约，wire code 命名为 `{capability}.{reason}`，删除或改变语义属于 Major 变更。" |
| 根 3.5.0 | ERROR-013 | 异常只带码、安全参数和 cause；traceId 由 L2B 写进错误信封 |
| 根 3.5.0 | §5.4 | "预期失败 MUST 抛出稳定 `BrixException`，MUST NOT 自行写 HTTP 状态、响应头或序列化错误体" |
| 根 3.5.0 | MANIFEST-022 | 拦截顺序的最后一步是 `stable error mapping`；"访问检查不通过的调用 MUST 以认证或授权错误拒绝（401 或 403）"；"Handler 的 `BrixException` MUST 按稳定错误目录映射；未预期异常 MUST 映射为 `platform.unknown`" |
| 根 3.5.0 | MESSAGE-030 第 2、3 项 | "`REJECTED`：Handler 以 `INVALID`、`DENIED`、`NOT_FOUND` 或 `CONFLICT` 类别的稳定 `BrixException` 结束"；"其他失败按 MESSAGE-015 重试、按 MESSAGE-028 停放" |
| 根 3.5.0 | CAP-005 | "所有 Host MUST 使用一致的 Capability ID、公共契约、版本规则和错误语义" |
| 根 3.5.0 | 附录 A 的 ERROR 组 | `gate: [exception-abi-test, error-boundary-trace-envelope-test, safe-parameter-dlp-test, negative-test, notification-delivery-test]`，`enforcementStatus: partial` |
| 标准链路收尾方案 | L7a（§10.7） | L2A 加 `ErrorCategory` 和 `ErrorCode.category()`，缺省 `INTERNAL` |

### 1.2 现行实现与证据（2026-12-11，brix `9a4b22c8`，共享环境运行中的主机 jar `37e7eecc`）

- `ErrorCategory`（L2A，3.3.0 起）有八个常量，按声明顺序：`INVALID`、`DENIED`、`NOT_FOUND`、`CONFLICT`、`ABORTED`、`UNAVAILABLE`、`DEADLINE_EXCEEDED`、`INTERNAL`（`ABORTED` 是 35a 加的）。
  - 它的说明写了各自的 HTTP 状态和命令的处置，并写"以后的次版本可能加类别"。
  - `ErrorCode.category()` 缺省是 `INTERNAL`，说明要求"调用方能引起的码都声明类别"。
- L2A 有 7 个码表、51 个码，都自己声明类别；`ErrorCodeCategoryTest` 核每个类自己声明，并冻住这 7 个类的清单。各码按类别分布如下（工具箱的 `pq37e-codes.py` 在运行中的 jar 上取出）：

  | 类别 | 码数 | 码 |
  |---|---|---|
  | `INVALID` | 0 | — |
  | `DENIED` | 2 | `command.access_denied`、`query.access_denied` |
  | `NOT_FOUND` | 1 | `persistence.entity_not_found` |
  | `CONFLICT` | 1 | `persistence.unique_constraint_violation` |
  | `ABORTED` | 2 | `persistence.optimistic_lock_conflict`、`persistence.lock_timeout` |
  | `UNAVAILABLE` | 12 | `external_http.circuit_open`、`external_http.rejected`、`external_http.failed`、`command.handler_offline`、`command.provider_missing`、`event.send_failed`、`notification.delivery.unavailable`、`notification.delivery.failed`、`persistence.unavailable`、`query.provider_missing`、`query.rejected`、`query.circuit_open` |
  | `DEADLINE_EXCEEDED` | 3 | `external_http.deadline_exceeded`、`persistence.timeout`、`query.deadline_exceeded` |
  | `INTERNAL` | 30 | `external_http.undeclared_service`、`external_http.target_forbidden`、`command.invalid`、`command.payload_too_large`、`command.no_active_transaction`、`command.transaction_rolled_back`、`command.outbox_append_failed`、`command.undeclared`、`command.tenant_unreached`、`event.invalid`、`event.undeclared`、`event.no_active_transaction`、`event.tenant_unreached`、`event.payload_invalid`、`event.payload_too_large`、`event.publish_failed`、`notification.request.invalid`、`notification.template.not_found`、`notification.template.invalid`、`persistence.data_integrity_violation`、`persistence.unit_of_work_missing`、`persistence.read_only_violation`、`persistence.tenant_scope_required`、`persistence.tenant_scope_violation`、`persistence.repository_rejected`、`persistence.failure`、`audit.policy_use_write_failed`、`query.invalid_request`、`query.serialization_failed`、`query.provider_failed` |

  - L2A 的码没有一个是 `INVALID`：它们都是插件用能力时的失败，插件把请求拼错，调用方改不了（D226）。
  - `INVALID` 留给插件自己的码，例如样例的 `sample-orders.order_invalid`。两个样例插件的 3 个码都声明了类别。
- brix 主代码里只有两个类读类别：
  - 端点：`EndpointFailures.status` 按类别答状态，400、403、404、409、409、503、504、500 依次对应上表的类别。
    - 它的 switch 没有 default，加了类别却不写状态就编译不过。
    - 三个码按记下的原因细分（38b，D229），码和类别都不变：
      - `audit.policy_use_write_failed`、`command.outbox_append_failed` 的原因是 `unavailable` 时答 503，是 `timeout` 时答 504，别的原因照答 500；
      - `query.provider_failed` 的原因是 `transient` 时答 503 和这个码；别的原因答 `platform.unknown`，状态按类别（ERROR-010，查询方案 §5.4）。
    - 这三个码的说明都写了这些原因和各自答的状态。
  - 命令：`CommandDelivery` 的拒绝组恰是 `INVALID`、`DENIED`、`NOT_FOUND`、`CONFLICT` 四个类别，别的类别都重试、停放。
  - 事件的投递按码判断，不读类别（§10.175 第 3 项）。例如 `persistence.unavailable` 时，等数据库回来。
- Dispatcher 自己的拒绝和失败不经类别，用 L2B 自己的码：

  | 拒绝 | 状态和码 |
  |---|---|
  | 没有认证 | 401 `ENDPOINT_AUTHENTICATION_REQUIRED` |
  | 令牌、租户上下文、权限不对 | 403 `ENDPOINT_*` |
  | 请求不合 Schema | 400 `endpoint.invalid_request` |
  | 没有路由 | 404 `endpoint.not_found` |
  | 媒体类型不支持 | 415 |
  | 过了截止时间 | 504 `endpoint.deadline_exceeded` |
  | 到了并发上限 | 503 `endpoint.rejected` |
  | 回答不合 Schema | 500 `platform.unknown` |
- 测试冻住这些：
  - `ErrorCodeCategoryTest` 核 L2A 的每个码类自己声明类别；
  - 各能力的契约测试冻住各自的码表：`CommandCapabilityContractTest`、`QueryCapabilityContractTest`、`NotificationCapabilityContractTest`、`PersistenceCapabilityContractTest`、`EventPublishExceptionTest`，策略审计的码表在 `ErrorCodeCategoryTest` 里。外部 HTTP 的 6 个码只核了声明，没有冻住的表（§4）；
  - `RuntimeShellEndpointControllerTest` 核每个类别的状态，表里恰有每个类别；也核三个码按原因细分的状态；
  - `EndpointEntryDispatcherTest` 核 `ABORTED` 答 409，span 和计量也对；
  - `CommandDeliveryTest` 和两种传输的一致性套件（`EventTransportConformance`）核四个类别拒绝命令，其余每个类别重试。用 `@EnumSource` 排除那四个，以后加的类别自动落在重试一侧。
- 文档：网站的端点指南有类别和状态的表，事件与命令指南列了重试的类别。
- 偏差（起草时发现）：`EndpointHandlingException` 是 L2A 自 3.0.10 起的公开类，抛出的一方自己定 HTTP 状态和码。
  - Dispatcher 自己用它：上面的访问拒绝，以及 `EndpointReplay` 对幂等键的检查。这是 L2B 的拒绝，可以自己定状态；但访问拒绝的码是大写的 `ENDPOINT_*`，同样不合 ERROR-012 的写法，第 39 项开工时一并看。
  - brix 平台两个模块的 Handler 也经它回答，不经类别：
    - 用到它的：platform-admin 有 13 个类（10 个 Handler 和 3 个辅助类），platform-tenant 有 3 个类（2 个 Handler 和 1 个辅助类）；
    - 答的状态：400、401、403、404、409、422、423、503，其中 422、423 不在八个类别的状态里；
    - 码是大写的，例如 `TENANT_NOT_FOUND`、`FIRST_OWNER_INVITATION_EXISTS`；
    - 两个辅助类里写着自己的"码 → 状态"表。
  - 按 §5.4 的"MUST NOT 自行写 HTTP 状态"和 ERROR-012 的 `{capability}.{reason}`，这是偏差，没有登记豁免。
  - 调用方按这些码写了判断：身份提供方的邀请接受流程（infra-adapter-identity-provider 的 `DispatcherInvitationAcceptance` 按 `TENANT_NOT_PENDING_ACTIVATION`、`FIRST_OWNER_ALREADY_EXISTS`、`FIRST_OWNER_INVITATION_EMAIL_MISMATCH` 分支），以及一次性回归的 `e2e_platform_ops_audit.cjs`、`e2e_bootstrap.cjs`。以后改它调用方要跟着改，所以按插线板规则排到单向门队列第 39 项，开工时先调查。
  - 本 RFC 不改它。ERROR-019 生效后它仍是偏差，由第 39 项处理。

### 1.3 问题

| 问题 | 后果 |
|---|---|
| 根没有类别这个集合 | MESSAGE-030 引用的四个类别在根里没有定义；改类别、改状态、加类别都不经根级审批；别的主机或协议适配器没有依据（CAP-005） |
| 各类别答的状态只写在 SDK 的说明和指南里 | 调用方按状态写重试和提示（两种 409：`ABORTED` 可以再试，`CONFLICT` 不要再试），这是插孔规格里的"失败时答什么"，根却不保护它 |
| 改一个码的类别算不算改语义，没有说法 | 35b、38a 给 36 个码明写了类别：9 个码在端点答的状态变了，4 个码在命令里由重试改为拒绝。这些都按"码的语义不变"处理，没有经根级审批。以后同样的改动会悄悄改变已接上的调用方看到的状态和命令的结局 |
| 有一条不经类别的旁路 | 平台两个模块自己写状态和大写的码（§1.2 末），第 39 项 |

### 1.4 业界做法（2026-12-11 查阅）

- Google 的 API 设计规范（AIP-193）要求服务的错误用 `google.rpc.Code` 里的规范码。规范码是一个固定的集合，`code.proto` 的注释给每个码写了对应的 HTTP 状态：

  | 规范码 | HTTP 状态 | 与本基线的类别 |
  |---|---|---|
  | `INVALID_ARGUMENT` | 400 | 对应 `INVALID` |
  | `PERMISSION_DENIED` | 403 | 对应 `DENIED` |
  | `NOT_FOUND` | 404 | 对应 `NOT_FOUND` |
  | `ALREADY_EXISTS`、`ABORTED` | 409 | 对应 `CONFLICT` 和 `ABORTED` |
  | `UNAVAILABLE` | 503 | 对应 `UNAVAILABLE` |
  | `DEADLINE_EXCEEDED` | 504 | 对应 `DEADLINE_EXCEEDED` |
  | `INTERNAL` | 500 | 对应 `INTERNAL` |
  | `UNAUTHENTICATED` | 401 | 本基线没有 |
  | `RESOURCE_EXHAUSTED` | 429 | 本基线没有 |
  | `FAILED_PRECONDITION` | 400 | 本基线没有 |
  | `UNIMPLEMENTED` | 501 | 本基线没有 |

  本基线把"状态不允许"归 `CONFLICT`，答 409；规范码把它归 `FAILED_PRECONDITION`，答 400。
- 重试的分法与 `ABORTED`、`CONFLICT` 的区分一致。`code.proto` 的说明是：
  - 只重试失败的那一次调用，用 `UNAVAILABLE`；
  - 要在更高一层整个重来，用 `ABORTED`；
  - 状态修好之前不要重试，用 `FAILED_PRECONDITION`。
- AIP-180（向后兼容）要求不以可能破坏合理的调用方代码的方式改变可见的行为。AIP-193 还说，没有机器可读标识的错误，改了它的消息也算不兼容的改动。
- RFC 9110：
  - 409 表示请求与目标资源的当前状态冲突，它举的例子是版本冲突；
  - 503 表示暂时处理不了；
  - 504 表示网关没有及时等到上游的回答。

---

## 2. 根蓝图的修订（写入 3.6.0）

### 2.1 §4.6 加两条

放在 ERROR-013 之后，前面的条款不变：

> - [BRX-RS-ERROR-018] 错误类别：每个 `ErrorCode` 属于下表八个类别之一（`ErrorCode.category()`）。类别说明失败的性质，与协议无关；Runtime 按它回答调用方（ERROR-019），命令的处置按 MESSAGE-030：
>
>   | 类别 | 含义 | HTTP 状态 | 命令的 Handler 以它结束时 |
>   |---|---|---|---|
>   | `INVALID` | 请求不合法，调用方须改请求 | 400 | 拒绝（MESSAGE-030 第 2 项） |
>   | `DENIED` | 调用方无权这样做 | 403 | 拒绝 |
>   | `NOT_FOUND` | 请求指名的对象不存在，或调用方无权知道它存在 | 404 | 拒绝 |
>   | `CONFLICT` | 请求与当前状态冲突，例如重复或状态不允许：状态改变之前，同一请求再试也失败 | 409 | 拒绝 |
>   | `ABORTED` | 一个并发的改动挡了路，例如别的写入先改了同一行、锁没有按时放开：这次放弃了，同一请求再试可能成功 | 409 | 重试、停放（MESSAGE-030 第 3 项） |
>   | `UNAVAILABLE` | 依赖现在不可用，同一请求稍后可能成功 | 503 | 重试、停放 |
>   | `DEADLINE_EXCEEDED` | 截止时间之前没有做完 | 504 | 重试、停放 |
>   | `INTERNAL` | 平台或插件自己的失败，调用方改不了 | 500 | 重试、停放 |
>
>   1. L2A 的每个码 MUST 显式声明类别。插件的码里，调用方能引起的 MUST 声明类别；没有声明的码按 `INTERNAL`；
>   2. 码的类别是它在错误目录里的语义的一部分（ERROR-012）：改变一个码的类别属于改变语义。要换类别，加一个新码并弃用旧码；
>   3. 类别的集合 MUST 只经根级 RFC 增加（Minor），增加时 MUST 同时写明它的含义、HTTP 状态和命令的处置。删除类别或改变一个类别的状态、处置属于 Major 变更。
> - [BRX-RS-ERROR-019] 按类别回答：
>   1. Capability 和 Handler 抛出的 `BrixException`，L2B MUST 按码的类别答状态，HTTP 上是 ERROR-018 表里的状态；
>   2. `INTERNAL` 的码，如果错误目录写明它以安全参数 `reason` 的固定值记下依赖不可用或超时，L2B MAY 按这个原因改答 503 或 504。码和类别不变，别的原因照答 500。这种细分只在 5xx 之内，MUST NOT 把平台或插件自己的失败答成调用方的错（4xx）；
>   3. Dispatcher 自己的拒绝（认证、tenant context、权限、请求无效、并发上限、截止时间、回答不合 Schema 等）按 MANIFEST-022 和 L2B 自己的码回答，不经类别。

### 2.2 附录 A：ERROR 组的 gate

ERROR 组的 `gate` 加一个，`enforcementStatus` 照旧是 `partial`：

| gate | 覆盖 | brix 里的证据 |
|---|---|---|
| `error-category-test` | ERROR-018、ERROR-019：L2A 的每个码声明类别，每张码表冻住；每个类别答它的状态，加类别不写状态就编译不过；四个类别拒绝命令，其余重试；细分只在 5xx 之内 | `ErrorCodeCategoryTest`（7 个码类都自己声明，类的清单冻住）；各能力的契约测试（`CommandCapabilityContractTest`、`QueryCapabilityContractTest`、`NotificationCapabilityContractTest`、`PersistenceCapabilityContractTest`、`EventPublishExceptionTest`，策略审计在 `ErrorCodeCategoryTest` 里；外部 HTTP 的 6 个码只核声明，见 §4）；`RuntimeShellEndpointControllerTest`（每个类别的状态，表里恰有每个类别；三个码按原因细分）；`EndpointEntryDispatcherTest`（`ABORTED` 答 409，span 和计量）；`CommandDeliveryTest` 和两种传输的一致性套件（`EventTransportConformance`：四个类别拒绝，其余每个类别重试） |

### 2.3 裁决记录

RFC-019 §2.3 的 GOVERNANCE-029 加三行，决策背景改为"见 RFC-019、RFC-020"：

> | 议题 | 唯一裁决 | 规范入口 |
> |---|---|---|
> | 错误类别 | 八个类别，各有含义、HTTP 状态和命令的处置；L2A 的码都声明类别，没有声明的按 `INTERNAL`；码的类别属于它的语义；加类别要经根级 RFC | ERROR-018 |
> | 按类别回答 | Capability 和 Handler 的预期失败按类别答状态；`INTERNAL` 的码按记下的原因可改答 503 或 504，只在 5xx 之内；Dispatcher 自己的拒绝照 MANIFEST-022 | ERROR-019 |
> | 命令的处置 | `INVALID`、`DENIED`、`NOT_FOUND`、`CONFLICT` 拒绝；`ABORTED`、`UNAVAILABLE`、`DEADLINE_EXCEEDED`、`INTERNAL` 重试、停放 | ERROR-018、MESSAGE-030 |

### 2.4 同一版里根的其他改动

同 RFC-019 §2.4，另补两处：

- §12.2 首段关于 3.6.0 的那一句，写上"错误类别、各自答的状态和命令里的处置，RFC-020"；
- GOVERNANCE-019 的最终冻结结论，写上"§4.6 新增 ERROR-018、ERROR-019"。

### 2.5 不改的现文

| 位置 | 为什么不改 |
|---|---|
| ERROR-007～ERROR-013 | 类别是码的属性，异常的形状不变，仍只带码、安全参数和 cause。错误信封也不加类别：加字段是加法，等有调用方要按它自动重试时再加（待办"用到时，或到期之前"一行） |
| MESSAGE-030 | 拒绝的四个类别、其余的重试和停放都不变。ERROR-018 的表只把处置并列写出，规范仍在 MESSAGE-030 |
| MESSAGE-028 | 事件的 Handler 失败不按类别处置，照旧重试、停放；投递按码判断 |
| MANIFEST-022 | 拦截顺序和"访问检查不通过以 401 或 403 拒绝"不变；ERROR-019 第 3 项指回它 |
| §5.4 | "MUST NOT 自行写 HTTP 状态"不变；现行的偏差由第 39 项处理 |
| ERROR-010 | 未预期的异常答 `platform.unknown`。typed Query 的 Provider 自己的失败答 `platform.unknown`，状态按类别（查询方案 §5.4）；原因是 `transient` 的答 503 和 `query.provider_failed`（38b） |
| CAP-005 | 照旧，ERROR-018、ERROR-019 让各主机、各协议适配器的错误语义有了根级依据 |

---

## 3. 专项蓝图

冲突扫描（2026-12-11）：在四份 ACTIVE 专项的全文里找 HTTP 状态码、错误码和"类别"：

| 现行 ACTIVE | 下一版 | 有关的条文 | 冲突 |
|---|---|---|---|
| multi-tenant 5.1.5 | 5.1.6 | §8.2 授权版本不一致答 401 `STALE_AUTHZ_VERSION`；§9.1 和红线 T-10 的提示与 JWT 冲突答 400 `TENANT_CONFLICT`；§9.3 选择上下文的 ticket 重放答 409/401；§9.6 和红线 T-22 的对象级越权答 403 `OBJECT_ACCESS_DENIED`；§9.8.3 的正反例和红线 T-11、T-29 的 403 | 无。401、400 `TENANT_CONFLICT` 和 Endpoint 级的 403 是 Dispatcher 在 Handler 之前的拒绝（ERROR-019 第 3 项）。对象级的 403 由 Handler 判，对应 `DENIED`。ticket 重放专项写的是 409 或 401，按类别答 409（`CONFLICT`）就合专项。码的大写写法与 ERROR-012 的 `{capability}.{reason}` 不一致，这是现有的，与本 RFC 无关 |
| super-admin 5.0.1 | 5.0.2 | §9 守卫显示 403；§14.1 的验收列 403 页面；BOOT-004 的 Bootstrap 会话过期答 401（§18.0b） | 无：都是前端的显示，或 Runtime 在 Handler 之前对 Bootstrap 会话的校验（10b-7a） |
| identity-auth 1.1.1 | 1.1.2 | 没有写 HTTP 状态和错误码类别的条文 | 无 |
| frontend 1.2.3 | 1.2.4 | 没有写 HTTP 状态和错误码类别的条文 | 无 |

四份专项只改继承的根版本，同 RFC-019 §3，`rebaseRequired` 不变。

---

## 4. 施工与影响

本 RFC 只写现状，代码不用改：

| 点 | 内容 | 要等 3.6.0 吗 |
|---|---|---|
| 37e | 本 RFC 草案 | 不用 |
| 37f～37h | 与 RFC-019 同批审批；根 3.6.0 和四份专项的候选稿；一批生效 | — |
| 37i | 生效后的文档同步，第 37 项收尾 | 要 |

| 层 / 模块 | 影响 |
|---|---|
| runtime-sdk-api（L2A） | 不用改：`ErrorCategory` 和 7 个码表已经如此。`ErrorCategory`、`ErrorCode` 的说明引的是 MANIFEST-022 和本方案 L7.3，3.6.0 生效后仍然成立；改引 ERROR-018、ERROR-019 登记在待办"下次改 runtime-sdk-api 的这几个类时"一行，不为它单独部署 |
| runtime-orchestrator（L2B） | 不用改：`EndpointFailures`、`CommandDelivery` 已经如此 |
| 插件 | 不用改：两仓只有两个样例插件有自己的码，都声明了类别 |
| 调用方 | 不用改：答的状态和命令的结局都不变 |
| 门禁 | `error-category-test` 的证据都在。缺口有两处：外部 HTTP 的 6 个码没有冻住的表，登记在待办"申请 Implementation Accepted 之前"一行；插件的码声明类别的门禁，照旧在待办"主线写第一个业务插件之前"一行 |
| 偏差 | 平台两个模块经 `EndpointHandlingException` 自己写状态：单向门队列第 39 项 |

---

## 5. 兼容性、迁移与回滚

- **兼容性**：只把现状写进根，插件和调用方都不用改，行为不变。
- **为什么是 Minor**：根 §12.2 把"新增向后兼容 Capability/Manifest/红线"算作 Minor。
  1. 本 RFC 把 L2A 自 3.3.0 起就有的类别写进根，不改分层、生命周期、通信和数据所有权；
  2. ERROR-018 第 2 项只约束以后的改动：以后改码的类别是 Major。它不改变现在的任何码；
  3. 有先例：RFC-001、RFC-016 把新增的约束算作 Minor。
- **风险**：

  | 风险 | 对策 |
  |---|---|
  | ERROR-018 第 2 项让纠正一个归错的类别变成 Major | 加一个新码、弃用旧码，旧码到下一个 Major 再删。L2A 的 51 个码里，45 个是第 35、38、37 项逐个调查后定的类别（§10.175～§10.178、§10.182、§10.184），外部 HTTP 的 6 个是 L8 定的（§10.8） |
  | 业务插件需要八个以外的类别（如 401、429） | 按 ERROR-018 第 3 项经根级 RFC 加（Minor，加法）。现在认证由 Dispatcher 在 Handler 之前答 401；端点到了并发上限答 503（`endpoint.rejected`）；登录的限流在身份提供方里，不经 Handler |
  | 现行的旁路（`EndpointHandlingException`） | 第 39 项 |
- **迁移**：无。
- **回滚**：没有代码改动可退。蓝图层面的回滚要新的 RFC（GOVERNANCE-009）。本 RFC 未批准时，根 3.5.0 保持 ACTIVE，现在的代码在 3.5.0 下也合规。

---

## 6. 备选

| 方案 | 做法 | 不选的理由 |
|---|---|---|
| A（推荐） | §2：类别、各自的状态和命令的处置写进 §4.6；码的类别属于它的语义；`INTERNAL` 只在 5xx 之内细分 | — |
| B | 只在 MESSAGE-030 旁列出四个拒绝类别，状态不写进根 | 状态是插孔规格，调用方按它写重试和提示；不写进根就能不经审批改，别的协议适配器也没有依据（CAP-005） |
| C | 改一个码的类别算 Minor，只要写进变更记录 | 已接上的调用方看到的状态和命令的结局会在次版本里变，不合 AIP-180 的做法和 ERROR-012 的本意。纠正归错的类别可以加新码 |
| D | 把类别换成规范码的全集（17 个，含 `UNAUTHENTICATED`、`RESOURCE_EXHAUSTED`、`FAILED_PRECONDITION`） | 现在没有码要用多出来的那些；认证由 Dispatcher 在 Handler 之前答，登录的限流在身份提供方里。以后要用，按 ERROR-018 第 3 项加，是加法 |
| E | 不许细分，`INTERNAL` 一律答 500 | 数据库不可用、超时时，策略审计和命令 Outbox 的写入、查询的暂时性失败都会答 500，与持久化码的 503、504 不一致（D229） |
| F | 错误信封带类别 | 加字段是加法；现在没有调用方要按它自动重试（待办"用到时，或到期之前"一行） |
| G | 本 RFC 顺带收掉 `EndpointHandlingException` | 改它调用方要跟着改，要先调查：码怎样改名，401、422、423 归哪个类别。这超出写现状的范围，排到第 39 项 |
| H | 不发 RFC-020，等下一批 | 第 37 项要等那一批才能关（D205）；RFC-019 的新码引的类别在根里没有定义 |

审批结果（2026-12-11，D246）：取方案 A。起草时定的四处写法（标准链路收尾方案 §10.186 第 2 项）负责人答"四处都照草稿"，C、E 不取。

---

## 7. 审批

需要 architecture-committee、security、SRE 批准。批准范围是 §2 的根 3.6.0 修订，与 RFC-019 同批；四份补丁版同 RFC-019 §3。批准记录写入本文状态行和 lock。

| 角色 | 记录 | 批准时间 |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-11:rfc-020:architecture-committee` | `2026-12-11T20:18:34+09:00` |
| security | `user-authorization:2026-12-11:rfc-020:security` | `2026-12-11T20:18:34+09:00` |
| sre | `user-authorization:2026-12-11:rfc-020:sre` | `2026-12-11T20:18:34+09:00` |

批准人：`jsq`。负责人 2026-12-11 答"两份都收"，起草时定的四处写法答"四处都照草稿"（标准链路收尾方案 §10.186，D246）。
