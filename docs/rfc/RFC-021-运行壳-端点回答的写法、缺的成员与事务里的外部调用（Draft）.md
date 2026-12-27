# RFC-021：端点的回答和载荷同一套写法、缺的成员不当成 0、事务里不许等外部服务（Draft）

> **文档类型**：RFC（根蓝图 Minor 修订的提案，按根 §12.2"新增向后兼容 Capability/Manifest/红线"一行）
> **状态**：已批准（2026-12-27，architecture-committee、security、SRE，决定记录 `user-authorization:2026-12-27:rfc-021`）。条款并入根蓝图 v3.7.0：MANIFEST-034（§5.4）、MESSAGE-032 第 4 项（§6.7）、DATA-048（§7.3）和 §2.4 的四处改正，与四份专项的补丁版同批，2026-12-27 生效。§4 的施工是单向门队列第 46、47、52 项，和这一批一起部署；命令的"准备"步骤还没有做，在待办里。本文是决策背景，**不指导施工**，施工依据是 ACTIVE 根蓝图
> **起草日期**：2026-12-27
> **依据基线**：runtime-shell 3.6.0（ACTIVE 根蓝图）；identity-auth 1.1.2、frontend 1.2.4、multi-tenant 5.1.6、super-admin 5.0.2（ACTIVE）
> **来源**：[标准链路收尾方案](../v3.3.0-运行壳-标准链路收尾-设计方案.md) §11.1 单向门队列第 46、47、52 项；待办"下次发根版本时"一行；[插件怎么调用外部服务](../v3.3.0-运行壳-插件调用外部服务-设计方案.md)
> **拟修订**：根蓝图 §5.4、§6.7、§7.3 各加或改一条，改正四处写错的地方（§2.4）；裁决记录加 `BRX-RS-GOVERNANCE-030`。发布根 3.7.0，Minor，`compatibilityEpoch` 保持 1；四份专项只改继承的根版本

本文沿用根蓝图的 RFC 2119 关键词约定。

---

## 0. 结论

1. **端点的回答，和事件、命令的载荷用同一套写法（第 46 项）。** 没有值的成员省略，不写 `null`；主机的 JSON 配置改变不了回答。今天载荷省略、端点的回答写 `null`，同一个类型有两种写法，带可选成员的回答写不成合自己 Schema 的样子。
2. **载荷里缺的成员，不再悄悄变成 0 或 `false`（第 47 项）。** 读进 Java 的 `int`、`long`、`boolean` 这类基本类型时，缺了或是 `null`，就按"解不开"处理：消息停放，码是 `EVENT_PAYLOAD_INVALID`、`COMMAND_PAYLOAD_INVALID`。今天读成 0，没有一处报错。
3. **数据库事务打开的时候，不许等外部服务（第 52 项）。** 插件在事务里调外部服务，平台当场拒绝。要改动外部系统（付款、下单），先在本地记下、提交，再由一个命令去做（负责人已经这样定；写进蓝图，等做这一步的时候）。
4. 顺带改正根里四处写错的地方（§2.4），都是代码早就按对的做了，或者照着写会被拒绝。
5. 两仓受影响的只有平台自己：六种回答里有可空的成员，前端一处判断要改（§4）。插件不用改：现在只有一个业务插件，它没有可空的成员，也不调外部服务。

---

## 1. 背景

### 1.1 现行条款

| 条款 | 现文（摘） | 缺什么 |
|---|---|---|
| §5.4 | "Handler MUST 返回声明 Schema 对应的类型化结果" | 没有说结果怎样写成 JSON |
| MESSAGE-032 第 2 项 | "值为 `null` 或空 `Optional` 的成员省略" | 只管事件和命令的载荷 |
| MESSAGE-032 第 4 项 | "不认识的成员忽略，不认识的枚举值读成空" | 没有说缺的成员读进基本类型时怎样 |
| DATA-028 | 端点、查询、命令、事件的处理程序都在 Runtime 开的工作单元里跑 | 没有说能不能在里面等别人的系统 |
| ERROR-014 | 外部调用的目标来自清单和主机的目录 | 同上 |

### 1.2 现状（2026-12-27，代码查过）

- 端点的回答由 `TypedEndpoints.output` 用主机的 mapper 写，空的成员是 `null`。`api` 模块不许用 Jackson 注解（MANIFEST-006），插件自己改不了。
- brix 的 Schema 里，端点的回答有六种带可空成员：`bootstrap-status`、`installation-quota`、`platform-admin`、`platform-tenant`、`first-owner-invitation`、`tenant-session`。其中五个成员写成"必填、可空"（`bootstrap-status` 的 `setupCodeExpiresAt`、`completedAt`，`installation-quota` 的 `expiresAt`、`refusalReason`、`updatedAt`）。
- `MessagePayloads` 明写着不对基本类型报错（D231）。`app-tenant` 因此把 0 当成过联系人的编号（§10.221）。
- 两仓没有插件调外部服务。

### 1.3 别人怎么做（2026-12-27 查阅）

- **空的成员**：[微软 Azure 的 REST 准则](https://github.com/microsoft/api-guidelines/blob/vNext/azure/Guidelines.md)写着"DO NOT send JSON fields with a null value from the service to the client"，缺的成员和 `null` 是同一个意思；[Protocol Buffers 的 JSON 写法](https://protobuf.dev/programming-guides/json/)写着"Serializers should not emit `null` values"。
- **基本类型**：Jackson 3 起缺省就是报错（`FAIL_ON_NULL_FOR_PRIMITIVES`）。
- **外部服务**：Stripe 的做法是每次改动外面的系统，前后各有一次本地提交，重来时用同一个编号（[Brandur 的说明](https://brandur.org/idempotency-keys)）。

---

## 2. 根蓝图的修订（写入 3.7.0）

### 2.1 §5.4：端点的回答怎样写

`EndpointInvocation<I>` 一段之后加：

> [BRX-RS-MANIFEST-034] Runtime MUST 把 Handler 返回的结果按 MESSAGE-032 第 2、3 项的规则写成 JSON，再按 `response.schemaRef` 校验：没有值的成员省略，不写 `null`；所以回答的 Schema 把可能没有值的成员写成选填。主机和插件的 JSON 配置 MUST NOT 改变端点的回答。错误回答由统一错误契约生成，不适用本条。

### 2.2 §6.7：MESSAGE-032 第 4 项

改为：

> 4. 读的时候，不认识的成员忽略，不认识的枚举值读成空（CAP-020、CAP-021）；缺的成员读成空。读进不能为空的类型（Java 的基本类型）时，缺的和为 `null` 的成员 MUST 按载荷解不开处理，MUST NOT 读成 0 或 `false`；

### 2.3 §7.3：事务里不等外部服务

DATA-029 之后加：

> [BRX-RS-DATA-048] 工作单元打开期间 MUST NOT 等待 Brix 之外的服务（§6.1）。插件在工作单元里经 `ExternalHttpCapability` 发出的调用，Runtime MUST 以稳定错误拒绝，不论这时有没有占着连接。唯一的例外是 `NotificationCapability` 按 ERROR-017 在提交时发送。平台自己的缓存、锁和文件存储不在此列，它们的等待按 RESILIENCE-001 有上限。

### 2.4 改正四处

| 位置 | 现在 | 改成 | 为什么 |
|---|---|---|---|
| §4.3，CAP-011 | 没有写 `capabilityId` 是什么 | 加一句：`capabilityId` 是契约类型的完整名 | 代码和两仓全部清单都这样写（D299） |
| §8.3 的示例 | `id: event-bus` | `id: io.runtime.sdk.capability.EventBusCapability` | 同上 |
| §5.1 的示例 | `policyRef: authenticated-user`，`resourcePolicyRef: tenant-directory-read` | `tenant-actor`，`granted-scope` | 照原样写，运行时拒绝；多租户 AUTHZ-012 也不许 |
| DATA-024 第 1 项 | 可用的注解里有 `ManyToMany`、`JoinTable` | 删掉这两个 | 它们的关联表没有 `tenant_id`，过不了多租户 §6.1，适配器在启动时已经拒绝（§10.269） |

### 2.5 附录 A 的 gate

| gate | 覆盖 |
|---|---|
| `endpoint-answer-vector-test` | MANIFEST-034：同一套样例，经端点回答和经载荷写出的 JSON 相同；主机改了 Jackson 的设置，回答不变 |
| `payload-vector-test`（已有） | MESSAGE-032 第 4 项：缺的、为 `null` 的基本类型成员，事件和命令都停放 |
| `external-call-boundary-test` | DATA-048：工作单元（读写的和只读的）里发出的调用被拒绝，一个字节都没有发出去；工作单元以外发得出去；持久化适配器在两种工作单元里都答"在" |

### 2.6 裁决记录

GOVERNANCE-029 之后加一条：

> [BRX-RS-GOVERNANCE-030] v3.7.0 修订裁决记录如下（决策背景见 RFC-021，architecture-committee、security、SRE 于批准日批准）；后续实现不得重新引入被否决语义：
>
> | 议题 | 唯一裁决 | 规范入口 |
> |---|---|---|
> | 端点回答的写法 | 和载荷同一套：没有值的成员省略，主机的 JSON 配置改变不了它 | MANIFEST-034 |
> | 缺的基本类型成员 | 按解不开处理，不读成 0 或 `false` | MESSAGE-032 |
> | 事务里的外部调用 | 不许，Runtime 拒绝 | DATA-048 |

其余照例改：文首、§12.2 首段、GOVERNANCE-019、§0.6、附录 A 和附录 B 的版本，`CHANGELOG-runtime-shell.md`。

---

## 3. 专项蓝图

四份专项只改继承的根版本，各出一个补丁版：identity-auth 1.1.3、frontend 1.2.5、multi-tenant 5.1.7、super-admin 5.0.3。

冲突扫描（2026-12-27，四份 ACTIVE 专项全文）：没有冲突。没有一处把端点的回答写成带 `null` 的样子，没有用 `ManyToMany`、`JoinTable` 或 `event-bus` 这个写法，也没有在事务里调外部服务的流程。身份认证专项 M3 的第三方登录（BRX-IA-CRED-006，还没有做）要向别家的登录服务换取身份，做的时候按 DATA-048 放在工作单元以外。

另有一条建议，不在本 RFC 的批准范围里：根 SECURITY-013 要求能跨租户的身份用防钓鱼认证器。部署自己的运维人员用什么证明身份（现在是管理端口上每人一把的钥匙，D399），根没有写。下次改 §10.1 时写明。

---

## 4. 施工与影响

| 项 | 改动 | 谁受影响 |
|---|---|---|
| 46 | `TypedEndpoints.output` 改用载荷的编解码；五个"必填、可空"的成员改成选填，两份 Schema 因此各出一个新的主版本（2.0.0），旧文件不动；平台管理端改一个类型（`InstallationQuotaDto`） | 六种平台自己的回答。读它们的只有平台自己的前端 |
| 47 | `MessagePayloads` 改设置；作者指南 | 处理程序的载荷类型里有基本类型、而发布方会省略那个成员的。两仓现在没有 |
| 52 | `ExternalHttpRuntime` 发出去以前问一次有没有打开的事务；外部服务指南改写 | 没有：两仓没有插件调外部服务 |

命令的"准备"步骤、清单里"对方认编号"的字段，等第一个要改动外部系统的插件来时先做（设计方案 §3.2）。

---

## 5. 兼容性、迁移与回滚

- **为什么是 Minor**：分层、生命周期、通信方式和数据所有权都不变；两仓的存量合规，没有仓外的插件。先例：RFC-001、RFC-016、RFC-019。
- **行为变化**：

  | 情形 | 现在 | 改后 |
  |---|---|---|
  | 端点的回答里没有值的成员 | `"memberId":null` | 没有这个成员 |
  | 载荷缺一个 `long` 成员 | 处理程序拿到 0 | 消息停放、告警 |
  | 在事务里调外部服务 | 能调，连接一直占着 | 当场报错 |

- **风险**：前端或脚本拿 `=== null` 判断回答的，会判错。两仓查过，没有这样判断的：平台管理端读回答时先把"没有"和 `null` 归成一样。
- **已经在路上的消息**：升级时 Kafka 里还没处理的事件，缺了基本类型成员的会停放。共享环境里没有这样的事件；停放的可以重放。
- **迁移**：无。**回滚**：代码可以退回，没有数据迁移。

---

## 6. 没有选的

| 方案 | 为什么不选 |
|---|---|
| 端点的回答照旧写 `null`，让插件把 Schema 放宽成可空 | 同一个类型两种写法；微软、谷歌都是省略 |
| 让主机用设置选 | 同一个插件在两台主机上回答不同（CAP-005） |
| 缺的基本类型成员只记日志，仍读成 0 | 没有人看日志时，错的数据已经写进库 |
| 事务里调外部服务只告警，不拒绝 | 对方一慢，连接照样用完 |
| 处理程序当场去付款 | 刚付完就断电，本地什么都没有（设计方案 §2） |

---

## 7. 审批

需要 architecture-committee、security、SRE 批准。批准范围是 §2 的根 3.7.0 修订和 §3 的四份补丁版。

| 角色 | 记录 | 批准时间 |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-27:rfc-021:architecture-committee` | `2026-12-27T07:29:42+09:00` |
| security | `user-authorization:2026-12-27:rfc-021:security` | `2026-12-27T07:29:42+09:00` |
| sre | `user-authorization:2026-12-27:rfc-021:sre` | `2026-12-27T07:29:42+09:00` |

批准人：`jsq`。负责人 2026-12-27 答"都按推荐 / 批准根蓝图 3.7.0，先记下再付款，去掉 hasPermission，这次破例改接口。"（标准链路收尾方案 §10.350）。负责人当时看到的是四件事的概述，没有打开本文；§2.4 的四处改正随后当天告诉了负责人，没有不同意见。
