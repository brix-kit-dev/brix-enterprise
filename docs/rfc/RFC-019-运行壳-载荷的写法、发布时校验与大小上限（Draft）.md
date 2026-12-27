# RFC-019：载荷的写法、发布时校验与大小上限（Draft）

> **文档类型**：RFC（根蓝图 Minor 修订的提案，按根 §12.2"新增向后兼容 Capability/Manifest/红线"一行：给已有的事件和命令写明载荷的插孔规格，插件面的方法签名不变）
> **状态**：已批准（2026-12-11，architecture-committee、security、SRE，决定记录 `user-authorization:2026-12-11:rfc-019`）。负责人 2026-12-10 按推荐批准标准链路收尾方案 §10.181 的 D239～D245，本 RFC 按 D244 起草。条款已并入根蓝图 v3.6.0 的 §6.7（MESSAGE-032～MESSAGE-034），2026-12-12 生效（标准链路收尾方案 §10.189）；按 §4 的施工是单向门队列第 37 项的 37b～37d，已完成并部署（标准链路收尾方案 §10.182～§10.184），插件的 Owner 总线已经照做。事件的旧发布路径（主机的直连总线和两条开发用事件总线）收事件时不按 Schema 校验，原由豁免 EX-2026-018 覆盖；这三条总线已在单向门队列第 40 项删掉（标准链路收尾方案 §10.194、§10.197），EX-2026-018 随之移除。契约生成器写出的检查与 Schema 不一致，由豁免 EX-2026-019 覆盖。本文是决策背景，**不指导施工**，施工依据是 ACTIVE 根蓝图
> **起草日期**：2026-12-10
> **依据基线**：runtime-shell 3.5.0（ACTIVE 根蓝图）；identity-auth 1.1.1、frontend 1.2.3、multi-tenant 5.1.5、super-admin 5.0.1（ACTIVE）
> **来源**：[标准链路收尾方案](../v3.3.0-运行壳-标准链路收尾-设计方案.md) §11.1 单向门队列第 37 项（§10.181，D239～D245）；第 36 项的 RFC 建议（§10.179，D237）
> **拟修订**：根蓝图 §6 新增 §6.7"载荷"，写三条新条款：`BRX-RS-MESSAGE-032`（载荷的写法）、`BRX-RS-MESSAGE-033`（发布事件时按 Schema 校验）、`BRX-RS-MESSAGE-034`（载荷的大小上限）；附录 A 的 MESSAGE 组加三个 gate；新的裁决记录 `BRX-RS-GOVERNANCE-029`。下一版 3.6.0，Minor，`compatibilityEpoch` 保持 1；四份专项只改继承的根版本，各出一个补丁版

本文沿用根蓝图的 RFC 2119 关键词约定。

---

## 0. 结论

1. 事件和命令的载荷是插件之间的插孔规格。根 3.5.0 只写了信封里有 `payload`（MESSAGE-021），没写三件事：
   - 载荷的 JSON 怎样写。第 36 项（2026-12-09～10）已经让 Runtime 用自己的编解码按固定规则写和读，与主机的 Jackson 配置无关，但规则只写在 Kafka 设计方案 D24 旁和作者指南里，改它不用经根级审批；
   - 发布时核不核 Schema。现在不核：不合 Schema 的事件随业务一起提交，到订阅方才失败、停放，重放也一样失败；
   - 多大算太大。现在不限：超过 Kafka 单条上限（1 MiB）的事件提交后在 Relay 停放，重放也发不出去，同一个事件在进程内传输却送得到。
2. 负责人 2026-12-10 批准了 D239～D245。按 D244，本 RFC 在根 §6 加一节"载荷"，写三条新条款：
   - MESSAGE-032：载荷由 Runtime 按固定规则写成 JSON、按同一规则读回，主机和插件的 JSON 配置改变不了它；每种传输原样交付，停放后重放也一样；改规则要经根级 RFC（D237，D231～D236）；
   - MESSAGE-033：发布事件时，按发布方 Manifest 声明的那个版本的 Schema 校验载荷，日期格式和整数范围也核；不合的在发布调用里以稳定错误 `event.payload_invalid` 拒绝，业务和事件一起回滚；违规只报路径和规则，不报值；校验关不掉，订阅方照旧宽松地读（D239～D241、D243）；
   - MESSAGE-034：事件和命令的载荷最多 262,144 字节（256 KiB，按写出的和传输带的 JSON 的 UTF-8 量），每台主机、每种传输一样，不能配置；超过的以 `event.payload_too_large`、`command.payload_too_large` 拒绝；每种传输和停放区都要能带、能重放上限大小的消息；大的内容经 `StorageCapability` 存放，载荷里放引用（D242）。
3. 只加约束，插件面的方法签名不变。两仓现在发布的事件都合规，按 Schema 算最坏也只有几 KB（§1.2）。拒绝的回答由 500 `platform.unknown` 变成 500 和事件自己的码。
4. 施工不等本 RFC：代码按 3.5.0 和本 RFC 都满足的写法做（3.5.0 不禁止校验和上限），37b～37d 各自部署（§4）。
5. 建议与 [RFC-020](RFC-020-运行壳-错误类别、各自答的状态和命令里的处置（Draft）.md)（错误类别、各自答的状态和命令里的处置写进根 §4.6，第 35 项的建议，37e 起草）一起发布根 3.6.0（Minor，`compatibilityEpoch` 保持 1）；四份专项只改继承的根版本，各出一个补丁版：identity-auth 1.1.2、frontend 1.2.4、multi-tenant 5.1.6、super-admin 5.0.2（§3）。

---

## 1. 背景

### 1.1 现行条款

| 文档 | 条款 | 现文（摘） |
|---|---|---|
| 根 3.5.0 | MESSAGE-021 | "事件 envelope MUST 包含：……`partitionKey` 和 `payload`。"载荷的写法、校验和大小都没有写 |
| 根 3.5.0 | MESSAGE-014 第 2 项 | 命令的请求指纹是"规范化载荷的 SHA-256。规范化的结构按 RFC 8785，数字取精确的十进制值、不转成双精度，并去掉值为 null 的对象成员" |
| 根 3.5.0 | MESSAGE-030 第 2、3 项 | 只有 `INVALID`、`DENIED`、`NOT_FOUND`、`CONFLICT` 类别的拒绝让命令以 `REJECTED` 结束；"其他失败按 MESSAGE-015 重试、按 MESSAGE-028 停放。重试也不会成功的投递失败（例如载荷解不开、发送方没有声明这个命令）MAY 不重试、直接停放" |
| 根 3.5.0 | MESSAGE-028 | "重试耗尽进入 DLQ/parking lot，MUST 可观测、可审计、可人工重放" |
| 根 3.5.0 | CAP-005 | "所有 Host MUST 使用一致的 Capability ID、公共契约、版本规则和错误语义" |
| 根 3.5.0 | CAP-020、CAP-021 | "DTO / Schema 新字段 MUST 可选并具有明确缺省语义"；"已发布枚举 MUST NOT 假设 closed world；消费者 MUST 对未知值 fail-safe" |
| 根 3.5.0 | BOOT-005 | "声明无 Factory、Factory 无声明、`handlerId`/Schema/策略不一致……均 MUST 使对应模块 Resolve Failed" |
| 根 3.5.0 | ERROR-007、ERROR-011、ERROR-012、ERROR-013 | 预期失败用 `BrixException` 的稳定子类；事务对它回滚；错误码目录是版本化契约，wire code 是 `{capability}.{reason}`；异常只带码、安全参数和 cause |
| 根 3.5.0 | DATA-024 第 6 项 | "成块的文件 SHOULD 经 `StorageCapability` 存放，实体只存引用" |
| 根 3.5.0 | A-22 | "Query/Command 客户端 MUST 由已声明 Schema 生成；字符串 Gateway 仅 L2B" |
| 根 3.5.0 | 附录 A 的 MESSAGE 组 | `gate: [codegen, schema-compatibility, transaction-fault-test]`，`enforcementStatus: missing-blocking` |
| Kafka 设计方案 | D24 及其补充 | 每个发布的事件在发布方的 api 构件里放 JSON Schema，构建时检查；载荷的线上格式由平台载荷编解码 `MessagePayloads` 按固定规则写和读（第 36 项） |

### 1.2 现行实现与证据（2026-12-10，brix `fe58ec41`）

现在发布一条事件（`OwnerOutboxEventBus.publishIntegration`）：查类型写在 `events.publishes` 里、可靠性、Outbox、Owner 的可写 Unit of Work、作用域和租户；然后用 `MessagePayloads` 写成 JSON，INSERT 进 Outbox。BEST_EFFORT 不进 Outbox，提交后交给发送方。没有一步看 Schema，也没有一步看大小；命令（`OwnerCommandBus`）也不看大小。Schema 只在构建期核（一致性测试 jar 的 `EventSchemaContract` 用插件给的样例），启动时只核对 Schema 文件在、`$id` 和版本对得上。拒绝抛 `EventPublishException`，它是普通的 `RuntimeException`、不带码，端点答 500 `platform.unknown`（ERROR-010），不合 ERROR-007。

两仓现在发布的事件。最坏情况按 Schema 算：字符串写满 `maxLength`、每个字符都转义成 6 字节，整数 20 字节；企业仓的插件清单没有发布事件：

| 事件 | 发布方 | 可靠性 | 最坏的载荷（字节） |
|---|---|---|---|
| `TenantFirstOwnerAccepted` | platform-tenant | CRITICAL | 135 |
| `IdentityAuditFactRecorded` | platform-identity | CRITICAL | 4,041（`affectedTenants` 没有 `maxItems`，唯一的生产方写空列表；再放 12,905 个 19 位的租户号也不超上限） |
| `FirstOwnerInviteeSetupCompleted` | platform-identity | CRITICAL | 36 |
| `SampleOrderPlaced` | sample-orders | STANDARD | 695 |
| `SampleOrderQuantityAdjusted` | sample-orders | STANDARD | 695 |
| `SampleOrderActivity` | sample-orders | BEST_EFFORT | 445 |

企业仓旧插件经旧直连总线发布的旧式事件没有清单、没有 Schema（标准链路收尾方案 §10.181 第 3 项）。

探针用部署 jar 自己的库（networknt json-schema-validator 3.0.6，端点校验请求和回答用的同一个）跑，源码和输出在工具箱（`templates/pq37-probes/`，`pq37-format-probe-20261210.txt`、`pq37-cost-probe-20261210.txt`、`pq37-insert-probe-20261210.txt`）。

校验库按 JSON Schema 2020-12 的原义，`format` 缺省只是注释：

| 值 | 缺省 | 打开 format 断言 |
|---|---|---|
| `date-time` 属性里的 `"2026-12-10T12:00:00"`（没有时区） | 过 | 拒 |
| `"2026-12-10T03:00:00Z"`、九位小数秒、`"2026-12-10T12:00:00+09:00"` | 过 | 过 |
| `date-time` 属性里的 `"not a time"` | 过 | 拒 |
| `date` 属性里的 `"2026-13-45"` | 过 | 拒 |
| `date` 属性里的 `"2026-02-30"` | — | 拒 |
| `int32` 属性里的 `2147483648`、`int64` 属性里的 `9223372036854775808` | 过 | 过（int32、int64 不是 JSON Schema 的标准 format，库不查；Java 的订阅方读不进 `int`、`long`，事件被停放） |

其余规则：`pattern` 不锚定（`[0-9]+` 收 `"a12"`）；`maxLength` 数码点（三个扩展 B 区汉字算 3）；值为 null 而属性不可为 null、多出的成员（`additionalProperties: false`）、缺必填属性都被拒；Schema 里的 `x-brix-classification` 是库不认识的关键字，编译时记一条 WARN。编解码写出契约子集以外的类型：`LocalDateTime` 是没有时区的 `"2026-12-10T12:00:00"`；`double` 是合法的 JSON 数（`0.1`、`1.0E21`），NaN 是字符串 `"NaN"`；`Duration` 是 `"PT1M30S"`；Map 里值为空 `Optional` 的成员写成 `"note":null`（第 36 项的说明本该省略，§10.179 第 17 项）。

代价（单线程，预热后 7 轮的中位数，微秒；"写出加校验"含写成文本、读成树、校验三步；写库在一次性的 postgres:15-alpine 上量）：

| 载荷 | 字节 | 只写出 | 写出加校验 | 再加 format 断言 | 写库 | 写库加提交 |
|---|---|---|---|---|---|---|
| `IdentityAuditFact` | 266 | 1.5 | 9.1 | 8.7 | 3,429 | 12,502 |
| 订单 5 行 | 785 | 5.3 | 34.6 | 33.9 | 3,128 | 9,126 |
| 订单 160 行 | 19,874 | 105 | 675 | 813 | 6,928 | 18,604 |
| 订单 640 行 | 79,554 | 408 | 2,992 | 2,964 | 19,199 | 22,666 |
| 订单 2080 行 | 260,756 | 1,596 | 10,970 | 12,157 | 34,984 | 53,126 |

几百字节的事件校验约 9 微秒，不到写库加提交的千分之一；255 KiB 时约 11 毫秒，约为写库加提交的五分之一。255 KiB 时量 UTF-8 字节数约 1 毫秒。

Kafka（共享环境，只读查看）：`brix.event.*`、`brix.parked.*` 主题的 `max.message.bytes` 是 1,048,588（broker 的缺省）；生产者的 `max.request.size` 没有设，缺省 1,048,576。一条记录除了载荷还有约 1,169 字节（信封其余字段、键、13 个头、批次），所以载荷最多约 1,047,406 字节；同一条记录停放时是 1,048,330 字节。超过时 broker 答 `RecordTooLargeException`，适配器把它归为永久的 `KAFKA_RECORD_REJECTED`，立即停放，重放的还是同一条记录。Relay 每轮每个 Outbox 最多认领 25 条，订阅一次最多取 10 条，都放在内存里：按 256 KiB 算，分别是 6.25 MiB 和 2.5 MiB。

### 1.3 问题

| 问题 | 后果 |
|---|---|
| 载荷的写法只写在方案和指南里 | 改编解码（或回到主机的 mapper）不经根级审批；别的语言的订阅方没有依据 |
| 发布时不核 Schema | 不合的事件随业务提交，到订阅方才失败、停放，重放也一样；发布方的缺陷落到订阅方和运维身上 |
| 不限大小 | 超过 1 MiB 的事件在 Kafka 上永远发不出去，在进程内送得到，两种传输的语义不同（CAP-005）；大载荷占 Relay 和订阅方的内存 |
| 拒绝不带码 | 答 500 `platform.unknown`，日志里只有异常文字；不合 ERROR-007 |

### 1.4 业界做法（2026-12-10 查阅）

- 发送方把关：Confluent Schema Registry 的 JSON Schema 序列化器可以在发送前按注册的 Schema 校验每条记录（`json.fail.invalid.schema`）。
- 大的内容用 claim check（企业集成模式）：存对象存储，消息里只放引用。
- 单条上限：AWS 的 SQS（2025-08）、Lambda 异步调用（2025-10）、EventBridge（2026-01）从 256 KB 提到 1 MB，计费仍按 64 KB 一份，更大的仍建议放 S3、传引用；Azure Service Bus 标准层是 256 KB；CloudEvents 规范要求中转方至少能转 64 KB 的事件；Kafka 缺省 1 MiB。
- 日期时间：RFC 3339 的 date-time 必须带时区偏移；JSON Schema 2020-12 的 `format` 缺省只是注释，要断言须由实现打开。

---

## 2. 根蓝图的修订（写入 3.6.0）

### 2.1 §6 新增 §6.7"载荷"

放在 §6.6 之后，前面各节的编号不变：

> ### 6.7 载荷
>
> 事件和命令的载荷是插件之间的契约，由 Runtime 写、核和量。
>
> - [BRX-RS-MESSAGE-032] 载荷的写法：
>   1. 事件和命令的载荷 MUST 由 Runtime 按一套固定的规则写成 JSON，并按同一套规则读回。主机和插件的 JSON 配置 MUST NOT 改变载荷：主机的 `spring.jackson.*` 属性、定制器、模块，以及主机或插件自己的 `ObjectMapper`，都不参与载荷的写和读；
>   2. 规则：记录的分量写成同名的成员；值为 `null` 或空 `Optional` 的成员省略，Map 里的也一样；字符串是 UTF-8，ASCII 以外的字符不转义；整数写出每一位；`BigDecimal` 保留标度和每一位，不用指数写法；`boolean` 照写，`false` 也写；`Instant` 写成 UTC 的 RFC 3339 date-time，小数秒有几位写几位；`LocalDate` 写成 RFC 3339 的 full-date；枚举写常量名；列表写成数组。其他类型按 Runtime 的写法写出，合不合契约由 MESSAGE-033 的校验定；
>   3. 只有 JSON 的值属于规格，成员的顺序、空白和转义不属于；
>   4. 读的时候，不认识的成员忽略，不认识的枚举值读成空（CAP-020、CAP-021）；
>   5. 每种传输 MUST 把载荷原样交给订阅方和命令的提供方，停放后重放也一样。命令的请求指纹（MESSAGE-014 第 2 项）按这样写出的载荷计算，在每种传输上相同；
>   6. Runtime MUST 用一致性测试里固定的样例载荷冻结第 2 项每种类型写出的 JSON。改变写出的 JSON 是插孔规格的改动，MUST 经根级 RFC。
> - [BRX-RS-MESSAGE-033] 发布事件时按 Schema 校验载荷：
>   1. Runtime MUST 在接受一条 Integration Event 之前，按发布方 Manifest 为该事件类型声明的那个版本的 Schema，用 JSON Schema 2020-12 校验 MESSAGE-032 写出的载荷：CRITICAL、STANDARD 在写进 Outbox 之前，BEST_EFFORT 在交给发送方之前；
>   2. `format` MUST 断言：`date-time` 是带时区偏移的 RFC 3339 date-time，`date` 是 RFC 3339 的 full-date。`integer` 的 `format` 为 `int32` 的值 MUST 在 32 位有符号整数的范围内，为 `int64` 或不写的 MUST 在 64 位有符号整数的范围内。契约 Schema 不写别的 `format`，契约生成器在构建时拒绝。以 `x-brix-` 开头的关键字是注释，不影响结果。其余关键字按 JSON Schema 的原义，例如 `pattern` 不锚定、`maxLength` 数码点；
>   3. 不合 Schema、没有载荷或写不出载荷的事件 MUST 在发布调用里以稳定错误 `event.payload_invalid` 拒绝。抛出的异常让所在的 Unit of Work 回滚（ERROR-011），业务写入和事件都不提交；发布方自己接住异常时，业务写入照常提交，事件既没有写进 Outbox，也不发送。这个码表示发布方自己的缺陷，不属于 MESSAGE-030 第 2 项的四个类别：在命令的 Handler 里遇到时，命令按第 3 项重试、停放；
>   4. 违规 MUST 只以 JSON 路径和规则表达（例如 `/targetId maxLength`），MUST NOT 带载荷里的值；路径里 Schema 没有声明的成员名（例如 Map 的键）也是载荷的数据，MUST 写成 `*`。违规写进拒绝时的结构化日志，不进错误的安全参数和回答（ERROR-013）；
>   5. 每个发布 MUST 声明 Schema。Runtime MUST 在插件启动时编译它，连同它经 `$ref` 引用的每个 Schema（`$ref` 只能指向类路径上的 brix Schema 或本文档里的位置），找不到或编不过时，按 BOOT-005 使该模块 Resolve Failed；
>   6. 校验 MUST NOT 能被主机或插件关掉，每台主机一样（CAP-005）；
>   7. 订阅方照旧宽松地读（MESSAGE-032 第 4 项），不再按 Schema 校验；
>   8. 命令的载荷不另做这一步校验：类型化客户端只收由已声明 Schema 生成的类型（A-22），这些类型构造时按 Schema 校验。
> - [BRX-RS-MESSAGE-034] 载荷的大小上限：
>   1. 事件和命令的载荷，按 MESSAGE-032 写出的 JSON 的 UTF-8 字节数，MUST NOT 超过 262,144 字节（256 KiB）；传输带的是同一个 JSON 值的另一种写法时（第 3 项：例如数都写成普通写法，`double` 的 `1.0E300` 写出 7 字节，带的是 301 位），按传输带的写法量也 MUST NOT 超过；
>   2. Runtime MUST 在接受之前量大小，先量大小、再校验 Schema。超过的 MUST 以稳定错误拒绝：事件是 `event.payload_too_large`，命令是 `command.payload_too_large`，安全参数只带类型、大小和上限。拒绝的方式和码的性质同 MESSAGE-033 第 3 项。写得出、读不回的载荷（例如位数超过 Runtime 能读的数）量不了传输带的大小，也送不到，MUST 同样拒绝：事件以 `event.payload_invalid`，命令以 `command.invalid`；
>   3. 上限对三种可靠性、每种传输、每台主机都一样，MUST NOT 可配置（CAP-005），只能经根级 RFC 调高；
>   4. 每种传输和停放区 MUST 能带、能重放载荷恰为上限的事件和命令，连同信封和头；主机建主题、配生产者和消费者时 MUST 容得下；
>   5. 大的内容（文件、影像、报告原文）SHOULD 经 `StorageCapability` 存放，载荷里只放引用（DATA-024 第 6 项）。

### 2.2 附录 A：MESSAGE 组的 gate

MESSAGE 组的 `gate` 加三个，`enforcementStatus` 照旧是 `missing-blocking`（组里原有的 gate 还缺）：

| gate | 覆盖 | brix 里的证据 |
|---|---|---|
| `payload-vector-test` | MESSAGE-032：样例载荷冻结每种类型写出的 JSON；主机的 Jackson 设置不改变它；两种传输原样交付，停放后重放也一样 | 金样例 `PayloadVectors` 和"主机设置不影响"测试（36a）；传输一致性套件的小数场景（36b） |
| `publish-validation-test` | MESSAGE-033：每条规则（format、整数范围、null、多余成员、缺必填、`x-brix-*` 不影响结果）；拒绝时业务一起回滚；违规不带值；启动时编不过就 Resolve Failed | `PayloadSchemasTest`（每条规则；违规只有路径和规则，Schema 没声明的成员名写成 `*`；指错的 `$ref` 编不过）、`OwnerOutboxEventBusTest`（不合的事件不写 Outbox、BEST_EFFORT 的不发，业务一起回滚，WARN 行不带值）、`PluginRuntimeManagerTest`（没写或编不过的 Schema 让插件起不来）、`EventSchemaContractTest` 和样例的 `SampleOrdersEventSchemasTest`（构建期与主机核得一样）（37c） |
| `payload-limit-conformance-test` | MESSAGE-034：超过上限的事件和命令被拒；两种传输都送得到上限大小的事件和命令，停放后重放得出去 | `PayloadLimitTest`（按 UTF-8 字节量；恰为上限不超、多一个字节超；按传输带的写法量，数都是普通写法；读不回的量不了）、`OwnerOutboxEventBusTest`、`OwnerCommandBusTest`、`KafkaEventBusCapabilityTest`（三条总线把超过的拒绝在写 Outbox 或发送之前，带大小和上限，事件总线的 WARN 行；恰为上限的写得进、发得出；先量大小、再校验；业务一起回滚；读不回的按无效拒绝）、传输一致性套件的四个场景（两种传输都送得到恰为上限的事件和命令，停放后重放得出去）（37d） |

### 2.3 新的裁决记录

GOVERNANCE-028 之后加一条，格式同它：

> [BRX-RS-GOVERNANCE-029] v3.6.0 修订裁决记录如下（决策背景见 RFC-019，architecture-committee、security、SRE 于批准日批准）；后续实现不得重新引入被否决语义：
>
> | 议题 | 唯一裁决 | 规范入口 |
> |---|---|---|
> | 载荷的写法 | Runtime 按固定规则写和读，主机和插件的 JSON 配置改变不了它；每种传输原样交付；改写法要经根级 RFC | MESSAGE-032 |
> | 发布时校验 | 在发布调用里按声明的 Schema 校验，日期格式和整数范围也核；不合的以 `event.payload_invalid` 拒绝，业务一起回滚；违规不带值；关不掉；订阅方宽松地读 | MESSAGE-033 |
> | 载荷的大小 | 262,144 字节（256 KiB），每台主机、每种传输一样，不能配置；超过的拒绝；传输和停放区容得下上限大小的消息；大的内容经 `StorageCapability` | MESSAGE-034 |

RFC-020 获批时，它的几行写进同一条，决策背景改为"见 RFC-019、RFC-020"。

### 2.4 同一版里根的其他改动

- 文首的版本、日期、替代和变更类型改为 3.6.0；§12.2 首段补一句"v3.6.0 是对 v3.5.0 的 Minor 修订（载荷的写法、发布时校验与大小上限，RFC-019），`compatibilityEpoch` 保持 1"，RFC-020 获批的一并写上。
- GOVERNANCE-019 的最终冻结结论改为 3.6.0 这一版：新增 §6.7 的 MESSAGE-032～MESSAGE-034，同步附录 A，其余正文沿用 v3.5.0。
- §0.6、附录 A、附录 B 里的专项版本和引用改为同批发布的四份专项，照 RFC-009 §3 的做法。
- `CHANGELOG-runtime-shell.md` 加 v3.6.0 一节。
- 发布清单在 37f 写定。

### 2.5 不改的现文

| 位置 | 为什么不改 |
|---|---|
| MESSAGE-021 | 信封的字段不变；载荷的规则写在 §6.7 |
| MESSAGE-014 第 2 项 | 指纹的规范化（RFC 8785）不变；MESSAGE-032 第 5 项只说指纹按写出的载荷算 |
| MESSAGE-030 | 拒绝、重试、停放不变；新码不属四个类别，按第 3 项处理 |
| MESSAGE-028 | 停放与重放不变；MESSAGE-034 第 4 项只要求停放区容得下上限大小的消息 |
| ERROR-007～ERROR-013 | 本 RFC 的码照这些条款：稳定子类、`{capability}.{reason}`、回滚、只带码和安全参数 |
| CAP-005、CAP-020、CAP-021、BOOT-005、A-22、DATA-024 第 6 项 | 照旧，新条款引用它们 |

---

## 3. 专项蓝图

冲突扫描（2026-12-10，四份 ACTIVE 专项全文检索事件、命令、Outbox、Kafka、载荷、JSON、Schema）：

| 现行 ACTIVE | 下一版 | 与本 RFC 有关的条文 | 冲突 |
|---|---|---|---|
| multi-tenant 5.1.5 | 5.1.6 | EVENT-001（只用根的信封，`payload` 在内）、EVENT-002（`TenantFirstOwnerAccepted` 是 CRITICAL，与业务写同一事务提交）、T-24；§10 的 EventBus 一行（L2B 校验信封） | 无：信封不变；`TenantFirstOwnerAccepted` 的载荷合 Schema，最坏 135 字节；校验不过时同一事务回滚，与 EVENT-002 一致 |
| super-admin 5.0.1 | 5.0.2 | TX-001、§8.5（CRITICAL 事实按根的信封、Outbox 和 Relay） | 无 |
| identity-auth 1.1.1 | 1.1.2 | AUDIT-001（认证事件写审计）；平台身份发的两种 CRITICAL 事件，专项不另定载荷格式 | 无：最坏 4,041 和 36 字节 |
| frontend 1.2.3 | 1.2.4 | §0.1 写明本文不定义后端的 Event | 无 |

四份专项只改继承的根版本，各出一个补丁版，`rebaseRequired` 不变（multi-tenant、super-admin 仍是 true）。super-admin 5.0.2 只改继承，不算"有内容改动的版本"，RFC-014 照旧等下一版（D205）。

发布清单在 37f 写定（2026-12-11，D246）：RFC-020 已获批，与本 RFC 一起并入根 3.6.0，四份专项各出上表的补丁版；候选稿每一处改动的依据见标准链路收尾方案 §10.186。

---

## 4. 施工与影响

施工照第 26 项的做法，代码不等本 RFC 批准（D244）：

| 点 | 内容 | 要等 3.6.0 吗 |
|---|---|---|
| 37a | 本 RFC 草案 | 不用 |
| 37b | `EventPublishException` 改成 `BrixException` 的稳定子类，带码表：`event.invalid`、`event.undeclared`、`event.no_active_transaction`、`event.tenant_unreached`、`event.payload_invalid`，旧直连总线另有 `event.send_failed`；原来三个只收文字的公开构造器弃用、留到 4.0，码是 `event.publish_failed`；总线把拒绝记一行 WARN `event=event.publish_refused` | 不用：ERROR-007 在 3.5.0 就要求 |
| 37c | 发布时校验（MESSAGE-033）；构建期的 `EventSchemaContract` 用同一个校验器，`Duration`、`Period` 按 string 核对；编解码省略 Map 里值为空 `Optional` 的成员（MESSAGE-032 第 2 项的"Map 里的也一样"由这一点做到） | 不用：3.5.0 不禁止 |
| 37d | 大小上限（MESSAGE-034），码 `event.payload_too_large`、`command.payload_too_large` 随检查一起加；传输一致性套件两种传输都跑上限大小的事件和命令、停放后的重放 | 不用 |
| 37e | RFC-020 草案 | 不用 |
| 37f～37h | 审批；根 3.6.0 和四份专项的候选稿；一批生效 | — |
| 37i | 生效后的文档同步，第 37 项收尾 | 要 |

| 层 / 模块 | 影响 |
|---|---|
| runtime-sdk-api（L2A） | `EventPublishException` 改成 `BrixException`，新构造器带码和安全参数，旧构造器弃用；`CommandSubmitException` 加 `command.payload_too_large` |
| runtime-orchestrator（L2B） | 校验器：插件启动时编译，断言 format、查整数范围，`x-brix-*` 是注释；编解码省略 Map 里的空 `Optional`；启动检查要求每个发布都有 Schema |
| 持久化适配器（Owner 的事件和命令总线） | 先量大小、再校验，然后写 Outbox 或登记 BEST_EFFORT 的发送；命令总线量大小 |
| Kafka 适配器 | 旧直连总线量大小；主题和生产者不用改：1 MiB 容得下上限加信封、头和停放头（§1.2） |
| 插件 | 不用改：两仓现在发布的事件都合规 |
| 回答 | 拒绝从 500 `platform.unknown` 变成 500 和事件的码；类别和状态由 RFC-020 写进根 |

企业仓的旧插件没有 `plugin-manifest.yaml`（EX-2026-015 豁免 MANIFEST-001，到主线把它们迁到清单为止），它们经旧直连总线发的事件没有声明的 Schema：MESSAGE-034 的上限对它们适用（37d），MESSAGE-033 无从核起。3.6.0 生效时按 D129 的做法给 MESSAGE-033 登记豁免，退出条件同 EX-2026-015；写法在 37h 定。

---

## 5. 兼容性、迁移与回滚

- **兼容性**：插件能发的少了：不合 Schema 的事件，超过 256 KiB 的事件和命令。两仓现在发布的事件都合规、远在上限以内（§1.2），没有仓外的插件；方法签名不变。捕获 `EventPublishException` 的插件照样接得住：还是那个类，只是带了码。
- **行为变化**：

  | 情形 | 现在 | 改后 |
  |---|---|---|
  | 不合 Schema 的事件 | 随业务提交，订阅方读不进时停放，重放也一样 | 在发布调用里拒绝，业务一起回滚 |
  | 载荷超过约 1 MiB 的事件（Kafka） | 提交后在 Relay 停放，重放也发不出去 | 在发布调用里拒绝 |
  | 载荷在 256 KiB 和 1 MiB 之间的事件或命令 | 送得到 | 拒绝 |
  | 拒绝的回答 | 500 `platform.unknown` | 500 和事件的码 |

- **为什么是 Minor**：根 §12.2 把"新增向后兼容 Capability/Manifest/红线"算作 Minor，把"破坏兼容"算作 Major。本 RFC 加了约束，但：
  1. 不改分层、生命周期、通信方式和数据所有权：事件照旧是提交后的事实，at-least-once 和停放都不变；
  2. 两仓的存量都合规，没有仓外的插件，数据库和迁移不动；
  3. 有先例：RFC-001、RFC-016 把新增的约束算作 Minor。
- **风险**：

  | 风险 | 对策 |
  |---|---|
  | 校验拖慢发布 | 几百字节的事件约 9 微秒；上限附近约 11 毫秒，约为写库加提交的五分之一（§1.2）；Schema 启动时编译一次 |
  | format 断言拒掉以前能过的值 | 两仓的契约 Schema 现在一个 `format` 也没写，不影响任何事件 |
  | 主线的业务插件需要更大的载荷 | 先按上限设计，大的内容经 `StorageCapability`；确有需要时经根级 RFC 调高（双向门） |
  | Outbox 里已经提交的、主题上已有的不合规事件 | 不重核，按原样投递；订阅方宽松地读，读不出的按 MESSAGE-030 第 3 项停放。共享环境里现在没有 |

- **迁移**：无。
- **回滚**：37b～37d 的代码可以退回，没有数据迁移；退回后的写法在 3.5.0 下也合规。蓝图层面的回滚要新的 RFC（GOVERNANCE-009）。本 RFC 未批准时，根 3.5.0 保持 ACTIVE，37b～37d 的做法在 3.5.0 下也合规。

---

## 6. 备选

| 方案 | 做法 | 不选的理由 |
|---|---|---|
| A（推荐） | §2：载荷的写法写进根；发布时在 Owner 的事件总线里校验；262,144 字节的上限；稳定的码 | — |
| B | 在 Relay 校验 | 事件已经提交，停放后重放也一样失败（D239 的备选） |
| C | 只在构建期核 | 只核插件给的样例，平台租户那个 Map 载荷就漏了（D239） |
| D | 订阅方校验 | 问题到了别人那里才暴露，也违背宽松地读（CAP-020、CAP-021，D239） |
| E | 上限 64 KiB | CloudEvents 的互通下限，最稳，但百行以上明细一类较大的结构化事实会被拒（D242） |
| F | 上限约 1 MiB | 同 AWS 现在的上限，但贴着 Kafka 的上限，主题和生产者都要改配置，单条代价高；以后再调低就是单向门（D242） |
| G | 上限可配置 | 同一个插件在一台主机上发得出、在另一台发不出，各主机语义不同（CAP-005，D242） |
| H | 构建期只许契约子集的 Java 类型 | 多出一套与 Schema 重复的规则；平台租户的 Map 载荷、用 `double` 的插件都要改（D243） |
| I | 只为两个新码另建一个 `BrixException` 子类，`EventPublishException` 不动 | 同一个发布方法抛两种异常，按 SDK 文档捕获 `EventPublishException` 的插件接不住载荷的拒绝；ERROR-007 的偏差还在（D241） |
| J | 规则不写进根，只写在 Kafka 设计方案和指南里 | 插孔规格不经根级审批就能改；方案和代码不能自己造架构（AUTH-004～AUTH-006） |
| K | 这次不发根，等下一批一起发 | 第 37 项要等那一批才能关（D205），或者改它的关闭条件（D244 的备选） |

---

## 7. 审批

需要 architecture-committee、security、SRE 批准。批准范围是 §2 的根 3.6.0 修订和 §3 的四份补丁版。批准记录写入本文状态行和 lock，施工提交引用本 RFC。

| 角色 | 记录 | 批准时间 |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-11:rfc-019:architecture-committee` | `2026-12-11T20:18:34+09:00` |
| security | `user-authorization:2026-12-11:rfc-019:security` | `2026-12-11T20:18:34+09:00` |
| sre | `user-authorization:2026-12-11:rfc-019:sre` | `2026-12-11T20:18:34+09:00` |

批准人：`jsq`。负责人 2026-12-11 答"两份都收"（标准链路收尾方案 §10.186，D246）。
