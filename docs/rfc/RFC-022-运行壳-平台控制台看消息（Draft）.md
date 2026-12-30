# RFC-022：平台控制台看消息（Draft）

> **文档类型**：RFC（根蓝图 Minor、多租户 Major、超管 Minor 修订的提案，分级的理由在 §8）
> **改过一次**：RFC-023 2026-12-28 先发布了，本文 2026-12-29 照新的基线核对过，负责人批准的是改过以后的这一版。主要改了五处：版本号往后排；超管 AUTH-007 和身份认证 MFA-004 照 RFC-023 §6 合成的写；多租户补登记一个代码里已有的字段（§5）；再验证由身份认证 M1 切片 4 的第三批做，不再等 M2；令牌的风险重写（§8 风险二）
> **状态**：已批准（2026-12-29，architecture-committee、security、SRE，决定记录 `user-authorization:2026-12-29:rfc-022`），批准的是企业仓 `faf83ba` 里的文字。条款并入根蓝图 v3.8.0（§2）、平台超管 v5.2.0（§3、§5，连同 RFC-014 的五处）、多租户 v6.0.0（§4、§5）和身份认证 v1.2.1（§3.1），前端 v1.2.7 只改继承的根，2026-12-30 生效；§6 是这一批的发布清单。发布以前照当时生效的版本又核对过一遍，没有一句的意思变了。施工是[消息页面](../v3.3.0-运行壳-消息页面-设计方案.md) §6 的第 3～5 点，做到哪一点看那里。本文是决策背景，**不指导施工**，施工依据是 ACTIVE 蓝图
> **2026-12-30 补注**：§8"风险二"里说的旧登录已经随切片 4 第二批删掉，豁免 EX-2026-002 同日移除，那一段说的"浏览器里没有令牌"现在是事实。批准过的文字没有改
> **起草日期**：2026-12-27
> **依据基线**：runtime-shell 3.7.0（ACTIVE 根蓝图）；identity-auth 1.2.0、frontend 1.2.6、multi-tenant 5.1.8、super-admin 5.1.0（ACTIVE）
> **来源**：[标准链路收尾方案](../v3.3.0-运行壳-标准链路收尾-设计方案.md) §11.1 待办第 5a 行；[消息页面的设计](../v3.3.0-运行壳-消息页面-设计方案.md)。方向负责人 2026-12-27 19:50 已定：页面放在平台控制台，只看，不带重放
> **拟修订**：根新加 HOST-025，LAYER-016 补半句，发布 3.8.0（Minor，`compatibilityEpoch` 保持 1）；多租户放宽红线 T-3 一处、登记一项，发布 6.0.0（Major，兼容代际 3 → 4）；超管加消息页面，发布 5.2.0（Minor）；身份认证跟着补几个字，发布 1.2.1（Patch）；前端只改继承的根版本，发布 1.2.7（Patch）

本文沿用根蓝图的 RFC 2119 关键词约定。

---

## 0. 结论

1. **平台管理员可以在控制台里看消息，只看不改。** 看得到一条消息走到了哪一步、停在哪里，和停下来的原因码。
2. **分两级。** 概况只有编号、类型、时间、状态和租户；内容要另一个权限，一次一条，个人信息、健康信息和密码一类的默认遮掉。
3. **每次看都先写平台审计**，写不成就不给看。
4. **数据由运行时给出**，控制台不直接读表，也不连 Kafka。
5. **不许重放、丢弃、重发。** 它们照旧走管理端口上带钥匙的运维接口。
6. **多租户的红线 T-3 放宽一处。** 平台跨租户看东西，原来只许一条路，看消息多一条。先批准、每次留记录这两项不变。按根的规矩这要升大版本，但谁都不用改东西（§8）。
7. 顺带改正两份专项里早就该改的旧文字，补登记一个代码里已有的字段（§5）。代码早已是对的。

---

## 1. 为什么三份蓝图都要动

| 蓝图 | 现在的规定 | 为什么挡住了这一页 |
|---|---|---|
| 根 LAYER-018 | 给运维模块加新的运维接口"MUST 经 Root RFC、安全评审和负向权限测试" | 看消息就是一样新的运维接口。这一条本身就要求写本 RFC |
| 根 LAYER-016 | 运维模块的"平台数据访问 MUST 仅经对应 Data Owner 的内部契约" | 消息表属于各个插件，由运行时受托收发，没有哪一个插件能代表大家给出 |
| 超管 §12.2 第 4 条 | 不做"跨租户业务数据查询" | 消息的内容是业务数据，要写明怎样才能看 |
| 多租户 T-3 | 平台的跨租户读写"必须是 allowlist internal contract，并记录平台审计" | 消息页把各个租户的消息列在一起，这就是跨租户读；它又不经内部契约，所以 T-3 要放宽 |
| 多租户 §6.4 | "跨租户访问只允许下表所列" | 表里没有看消息这一项 |

现状（2026-12-27，查过代码）：停下来的消息只有 `/actuator/outbox`、`/actuator/events` 看得到，在管理端口上，没有内容，也没有正常的消息。根 MESSAGE-028 要求停下来的消息"可观测、可审计、可人工重放"，缺的是给人看的页面。今天的四种消息，载荷里只有编号、动作名和一个已经遮过的来源地址；以后业务插件的载荷里会有患者信息，所以现在就分两级，敏感的成员默认遮掉。

**别人怎么做**（2026-12-27 查阅，逐字核对过）。医院集成平台里常用的 InterSystems IRIS，把看消息头（`%Ens_MessageHeader`，"Controls access to message header data"）和看内容（`%Ens_MessageContent`，"Controls access to the contents of messages"）分成两项权限，运维角色 "do not have access to the contents of messages"（[权限和角色](https://docs.intersystems.com/irisforhealthlatest/csp/docbook/DocBook.UI.Page.cls?KEY=EGMG_security)）；每次看内容记一条审计 `ViewContents`，默认打开（[审计事件](https://docs.intersystems.com/irisforhealthlatest/csp/docbook/DocBook.UI.Page.cls?KEY=AAUDIT)）。本 RFC 照它分两级。有两处比它严，都是我们自己的蓝图要的：看列表也记审计（T-3）；有内容权限的人看内容，敏感的成员也遮着（根 S-3、SECURITY-009）。

---

## 2. 根蓝图的修订（3.8.0）

下面各表里，<ins>下划线</ins>是新加的，<del>删除线</del>是去掉的，其余是现在的原文；"……"是没有改、略去的部分。

### 2.1 新加一条（§8.1，HOST-024 之后）

> [BRX-RS-HOST-025] HOST-024 的只读 Runtime 运维视图 MAY 带一个消息视图，让运维模块看一条消息（事件或命令）走到了哪一步：
>
> 1. 它是一项特权，MUST 在 `platform-operational.yaml` 的特权 allowlist 里写明才给，没有写明 MUST fail-closed。业务插件 MUST NOT 取得它；
> 2. 它给两样。概况：编号、种类、类型、发布方、scope、租户、时间、状态、次数、原因码、追踪标识，每个订阅或命令处理方的处理结果，停放清单，积压条数和最老一条的时间；其中 MUST NOT 有载荷和 `partitionKey`。内容：一条消息的载荷，一次一条，MUST 按 Schema 标的数据分类默认脱敏（SECURITY-009）：遮掉 secret、credential、PII 和 financial/health 的成员，没有标分类的、分类不认识的也遮掉；
> 3. Runtime 从 Outbox、Inbox、命令的结果记录和 Broker 的停放处、消费位置读出这些，只读；本条就是 DATA-006 要的登记。它 MUST NOT 重放、丢弃、重发，MUST NOT 加入业务订阅的消费组或改它的位置，MUST NOT 读 Owner 的业务表，MUST NOT 把表名、连接、Repository 或 Broker 客户端交给运维模块；
> 4. 运维模块每读一次，MUST 先写成平台审计再把内容给出去，写不成 MUST 拒绝。看内容 MUST 用单独的 permission；载荷 MUST NOT 进日志、指标、Trace、审计和缓存。

意思：运行时可以把消息给平台控制台看，只能看。概况和内容分开许可，每次看都留记录。内容里的个人信息、健康信息和密码一类默认遮掉。

`partitionKey`（分组键，决定哪些消息要按次序处理）由插件自己定，可能是病人编号，所以概况里不给。

现在的 Schema 用到的分类里，`personal`、`credential`、`secret` 遮掉；`operational`、几种编号（`internal-identifier`、`technical-identifier`、`pseudonymous-identifier`）和写的时候已经遮过的 `personal-masked` 照样显示。今天的四种载荷因此一个成员都不会少看到。

### 2.2 改一句

| 位置 | 改成 | 意思 |
|---|---|---|
| §3.3 LAYER-016 末句 | 其平台数据访问 MUST 仅经对应 Data Owner 的内部契约<ins>（看消息经 Runtime 的消息视图，HOST-025）</ins>，MUST NOT 因“平台模块”身份直接注入任意 Repository/Service。 | 控制台的数据照旧向数据的主人要；只有消息，向运行时要 |

LAYER-018、HOST-017、HOST-021、HOST-024 和红线 A-26 都不改：视图仍然只读，`OperationalContext` 不加方法，内部契约的规矩不动。MESSAGE-031 也不改：它管的是给插件用的查询，插件照旧只查得到自己发的命令。

### 2.3 附录

- 附录 A 的 HOST 一行，gate 加 `operational-message-view-test`：没有写明特权的运维模块拿不到；概况里没有载荷和 `partitionKey`；内容里敏感的、没有标分类的成员都遮着；读的前后，消费组的位置和几种表都没有变。
- GOVERNANCE-030 之后加一条：

> [BRX-RS-GOVERNANCE-031] v3.8.0 修订裁决记录如下（决策背景见 RFC-022，architecture-committee、security、SRE 于批准日批准）；后续实现不得重新引入被否决语义：
>
> | 议题 | 唯一裁决 | 规范入口 |
> |---|---|---|
> | 运维模块怎样看消息 | 经 Runtime 的只读消息视图，要特权批准；概况和内容分开给，内容另要 permission，敏感的成员默认遮掉；每读一次先写平台审计；不直接读表，不连 Broker，不能重放、丢弃、重发 | HOST-025、LAYER-016 |

其余照例改：文首、§12.2 首段、GOVERNANCE-019、§0.6、附录 A 和附录 B 的版本，`CHANGELOG-runtime-shell.md`。

---

## 3. 超管的修订（5.2.0）

[RFC-014](RFC-014-超管-平台权限目录只有一个来源（Draft）.md) 写明随超管有内容改动的版本审批；5.1.0 只收了 RFC-023，把它留给这一版。它的五处照原文并入，文中写的 5.1.0 改成 5.2.0，另有两处跟着本 RFC 变：权限目录从 10 个 ID 变成 12 个；§12.2 第 4 条见下表。

| 位置 | 改成 | 意思 |
|---|---|---|
| §0 表"MVP 范围" | ……租户列表与状态变更、审计日志<ins>、消息（只看）</ins> | 这一版多做一页消息 |
| §0 表"跨 Owner 协作" | 只通过 `OperationalContext` 调用 descriptor 已声明且 privilege allowlist 批准的版本化内部契约<ins>，看消息经它的消息视图（`BRX-SA-OWNER-006`）</ins>；禁止 `AdminCapability` / `PlatformAdminCapability`…… | 看消息走的也是同一个入口 |
| §0.1 第 4 项，末尾 | ……获得最小权限。<ins>看消息见 `BRX-SA-OWNER-006`。</ins> | 平台超管默认看不到业务数据；看消息另有规矩 |
| §2.1，OWNER-005 之后 | <ins>[BRX-SA-OWNER-006] `platform-admin` 经 `OperationalContext` 的消息视图看消息（根 `BRX-RS-HOST-025`），特权写在 `platform-operational.yaml` 的 allowlist 里。看内容用单独的权限，一次一条，敏感的成员由 Runtime 遮掉。每次看都先写平台审计，写不成不给看。回答不进缓存。</ins> | 控制台怎样看消息，几条规矩写在一处 |
| §3.3 的种子、§4 的 `PermissionCode` | <ins>`platform:message:read`，"查看消息的收发情况"，`PLATFORM_MESSAGE_READ`</ins>；<ins>`platform:message:read-payload`，"查看消息内容"，`PLATFORM_MESSAGE_READ_PAYLOAD`</ins> | 两个新权限，现在都给平台超管 |
| §5"最小动作" | ……租户创建/状态变更<del>和</del><ins>、</ins>FIRST_OWNER 邀请发起/重发/撤销<ins>、查看消息和查看消息内容</ins>。 | 两个新的审计动作 |
| §5 表 `targetType` | `PLATFORM_ADMIN`、`TENANT`、`INVITATION`、`SELF`<ins>、`MESSAGE`</ins> 等 | 审计里写得出"看的是哪条消息" |
| §5 `BRX-SA-AUDIT-001` | ……通知正文、variables<ins>、消息的载荷和 `partitionKey`</ins>或 Provider 原始消息。 | 审计只记谁看了哪一条，不抄内容 |
| §6 表，审计日志之后 | <ins>加三行，见下</ins> | 三个只读的接口 |
| §6 `BRX-SA-ENTRY-002` | ……Factory 只能通过 `OperationalContext` 获取已声明内部契约<ins>和 Runtime 的消息视图</ins>。…… | 同一条规矩写在别处的一句，照着补 |
| §6 `BRX-SA-AUTH-007` | `POST /api/platform/admins`、`PATCH /api/platform/admins/{id}/revoke`、`POST /api/platform/admins/{id}/reset-password`、`POST /api/platform/tenants`、`PATCH /api/platform/tenants/{tenantId}/status`<ins>、`GET /api/platform/messages/{messageId}/payload`</ins>，首位负责人邀请的发起、重发和撤销，以及修改平台安全设置的 Endpoint MUST 在 access policy 中声明再验证：…… | 看内容以前要再验证一次身份，和新增超管一样。再验证由身份认证 M1 切片 4 的第三批做，那时几处一起生效 |
| §9 表，审计日志之后 | <ins>消息，`/platform/messages`，`usePlatformMessages`，`PlatformMessageRepository`</ins> | 页面、地址和前端的名字 |
| §9 表下 | <ins>消息页的编号都是字符串，内容按文字显示，不解析，遮掉的成员看得出是遮掉的。页面写明看不到 `BEST_EFFORT` 消息和超过保留期的消息。</ins> | 19 位的编号不会显示错；遮了什么、看不到什么，页面上说清楚 |
| §12.1 第 13 条 | <ins>13. 只看的消息页：最近的消息、一条消息走到哪一步、停下来的和积压；看内容按 `BRX-SA-OWNER-006`。</ins> | 范围里加上这一页 |
| §12.2 第 4 条 | 计费、订阅、配额<del>和</del><ins>的管理与计量，以及</ins>跨租户业务数据查询<ins>；只读查看安装级配额在做（§6）；看消息按 `BRX-SA-OWNER-006`</ins>。 | 仍然不做跨租户查业务数据；看消息是唯一写明的例外（前一半是 RFC-014 的） |
| §12.2 第 11 条 | <ins>11. 在控制台里重放、丢弃、重发消息（照旧用管理端口上的运维接口）。</ins> | 这一页不能动消息 |
| §14.1 第 14 条 | <ins>14. 没有内容权限的令牌看不到内容；内容里敏感的、没有标分类的成员都遮着；审计写不成时什么都看不到；概况里没有载荷和 `partitionKey`；19 位编号的末位不变。</ins> | 做完怎么验 |
| §14.2 "Owner 边界"一行 | BRX-SA-OWNER-001..<del>005</del><ins>006</ins>……dependency + transaction tests<ins>，看消息的反例测试</ins> | 测试的清单也写上 |

§6 加的三行：

| method/path | authentication | authorization | tenantContext | idempotency |
|---|---|---|---|---|
| `GET /api/platform/messages` | Platform Token | `platform:message:read` | forbidden | not-applicable |
| `GET /api/platform/messages/{messageId}` | Platform Token | `platform:message:read` | forbidden | not-applicable |
| `GET /api/platform/messages/{messageId}/payload` | Platform Token | `platform:message:read-payload` | forbidden | not-applicable |

### 3.1 身份认证跟着补几个字（1.2.1）

| 位置 | 改成 | 意思 |
|---|---|---|
| §7 `BRX-IA-MFA-004` | ……跨租户的写操作<ins>、看消息内容</ins>（端点清单只写在 super-admin `BRX-SA-AUTH-007`）；…… | 哪些操作要再验证，两份写得一样 |

---

## 4. 多租户的修订（6.0.0）

| 位置 | 改成 | 意思 |
|---|---|---|
| 红线 T-3 | platform-operational 的跨租户读写必须是 allowlist internal contract<ins>，只有看消息例外：经 allowlist 批准的 Runtime 消息视图，只读（根 `BRX-RS-HOST-025`）</ins>，并记录平台审计；其余跨租户访问只能是 §6.4 登记的项 | 红线放宽一处：看消息可以走另一条路。先批准、每次留记录这两项不变 |
| T-3 的门禁 | descriptor Schema（运维描述文件不能声明查询）+ access-policy test <ins>+ 根的 `operational-message-view-test`</ins> | 有测试守着 |
| §6.4 表 | <ins>加一行，见下</ins> | 把"平台超管看消息"登记进去：能看什么、不能看什么 |
| §6.4 表下，第 3 点之后 | <ins>4. `platform-message-view` 没有访问键：它只读消息的记录，不进入任何租户，第 1 点不适用。</ins> | 别的几项是先认准一个租户再进去；这一项看的是全部消息，但碰不到租户的业务表 |
| §6.3 第 4 点 | ……都经 descriptor 已声明且 privilege allowlist 批准的内部契约<ins>或 Runtime 的消息视图（根 `BRX-RS-HOST-025`）</ins>执行；涉及租户表的访问按 §6.4 登记。…… | 同一条规矩写在别处的一句，照着补 |
| §11.5 第 2 条 | 跨租户只读查询与聚合由对应 Data Owner 经版本化内部契约提供给 `platform-admin`<ins>，消息由 Runtime 的消息视图提供（根 `BRX-RS-HOST-025`）</ins>，每次调用记 Platform Audit（§10.1），涉及租户表的访问按 §6.4 登记。…… | 同一条规矩写在别处的一句，照着补 |
| `BRX-TENANT-CONTRACT-005` 首句 | `platform-admin` 读写租户数据都使用 `brix.internal.tenant.administration`<ins>；看消息经 Runtime 的消息视图</ins>。…… | 同一条规矩写在别处的一句，照着补 |
| §18 "Layer 2B" 一行 | `platform-admin` 的读取与运维写都通过 `OperationalContext → TenantAdministration`（内部契约）<ins>，看消息经它的消息视图</ins>；不定义超管/租户 Capability | 同一条规矩写在别处的一句，照着补 |

§6.4 加的一行：

| 登记项 | 依据 | 访问键与来源 | 可访问的租户表 | 读写 | 审计 |
|---|---|---|---|---|---|
| 平台超管看消息 `platform-message-view` | T-3；根 `BRX-RS-HOST-025`；super-admin OWNER-006 | 没有。概况跨全部租户，一次最多 100 条，可以按类型、状态、编号、时间筛选；内容按一条消息的编号，一次一条，敏感的成员遮掉 | 各插件的 Outbox、Inbox 和命令的结果记录（平台受托，根 DATA-004），以及 Broker 的停放处和消费位置。不含任何业务表 | 只读 | Platform Audit：概况 `MESSAGES_VIEWED`，内容 `MESSAGE_PAYLOAD_VIEWED`；`affected_tenants` 是回答里出现的租户，平台级的消息没有租户 |

---

## 5. 顺带改正的旧文字

都是待办里写明"下次修订这份专项时"改的。代码早已是对的，改的只是文字；最后一行是补登记。

| 位置 | 改成 | 意思 |
|---|---|---|
| 超管 §2.1 的表 | <del>version 一列（四行都写 `1.0.0`）</del>；表下加<ins>版本以提供方描述文件的 `internalContracts.provides` 为准。</ins> | 契约升过几次版，这一列早就不对 |
| 多租户 §8.2 第 2 项 | 不一致即拒绝（HTTP 401 <del>`STALE_AUTHZ_VERSION`</del>），客户端须重新走 refresh / select-context 取新 Token。 | 只说答 401；那个错误码从来没有用过 |
| 多租户 §9.6 第 3 步 | 否则 403 <del>OBJECT_ACCESS_DENIED</del><ins>（类别 `DENIED`，码由资源 Owner 按根 ERROR-012 定）</ins> + 审计 | 同上 |
| 多租户 §9.8 验收表第 10、11 行 | 401 <del>`STALE_AUTHZ_VERSION`</del>；403 <del>`OBJECT_ACCESS_DENIED`</del> 并写审计 | 同上 |
| 多租户 §8 "Refresh Token" | <del>两段 JWT 的 Header 和 Claims</del>；改成<ins>刷新令牌是高熵随机值，不是 JWT。身份、绑定的 `context_id`、轮换、重放检测和撤销都在服务端的记录里（根 SECURITY-005）。</ins> 必选 Claims 从"四类"改成<ins>三类</ins>（Actor、Subject、Identity） | 登录服务一直这样发，从来没有发过那种 JWT |
| 多租户 §9.3 的表和 Phase 2 | Access Token <del>/ Refresh Token</del> 的 `cid` claim<ins>，刷新令牌在服务端绑定的同一个 `context_id`</ins> | 和上一行一致 |
| 多租户 `AUTHZ-006` 末句 | 插件 MUST NOT 以<del>已弃用的 `AuthContextCapability.getAuthorizedScopes()` 或</del>自行解析的角色作为数据范围来源。 | 那个接口 2026-12-23 已经删掉 |
| 多租户 `BRX-TENANT-CONTRACT-007`，末句之前 | ……不需要先行 Root RFC。<ins>访问判定另带当前上下文的全部有效权限和各自的数据范围（`effectivePermissions`，按同一授予表计算，没有租户角色时为空）：它用来描述会话（`BRX-TENANT-AUTHZ-009`），也供 Runtime 判定同一次调用里再发起的查询和命令；它不是当前 Endpoint 的授权结果，MUST NOT 拿来代替命中的权限与数据范围。</ins>插件 MUST NOT 自行计算权限。 | 补登记一个代码里已有的字段，员工控制台靠它决定显示哪些菜单。负责人 2026-12-28 已定保留 |

---

## 6. 发布

1. **先批准，再发布，然后才写要靠这些句子的代码。** 根 3.7.0 那次是代码先合并、最后发布，因为那些代码不违反当时生效的版本；这次的代码会违反现在的 LAYER-016 和 T-3，所以次序反过来。
2. 五份蓝图同批发布：根 3.8.0、超管 5.2.0、多租户 6.0.0、身份认证 1.2.1、前端 1.2.7。
3. 发布那一刻，别的句子有批准了的，放进同一批：2026-12-27 已经请负责人定的六句里还剩五句（收尾方案 §11.1"下次发根版本时"一行；第 5 句已经随 RFC-023 生效）。没有批准的不等，下一次再发。它们的文字不在本 RFC 的批准范围里。

冲突扫描（2026-12-27，五份 ACTIVE 蓝图全文；独立评审和进度跟踪会话又各核对过一遍。2026-12-29 又逐行看过 RFC-023 改的各处，并把引的原文对新的五份重新核对）：要改的都在 §2～§5。看过、不用改的：根的红线 S-3、S-4 和 SECURITY-008、SECURITY-009（敏感数据要分类、要脱敏，secret 不得经前端暴露），由 HOST-025 第 2、4 项照做；根 MESSAGE-024 不许 Relay 读插件的业务表，消息视图同样不读；多租户 OWNER-004、§11.5 第 3 条和 T-23 说的是平台的写，这里没有写；超管 AUTH-001、TENANT-002 说平台超管不是任何租户的成员，看消息不进入任何租户，不受影响。

---

## 7. 施工与影响

| 项 | 改动 | 谁受影响 |
|---|---|---|
| 运行时 | `RuntimeOperationalView` 加消息视图，照 allowlist 检查特权；发件表、收件记录、积压各加只读的读法 | 只有平台自己的适配器和测试替身要跟着实现 |
| 超管后端 | 三个端点、两个权限（前滚迁移）、两个审计动作，一条审计能记几个租户 | 平台管理员换过一次令牌才有新权限：新登录的令牌 15 分钟一换，重新登录也会换 |
| 超管前端 | 一页、一个菜单 | — |

业务插件不用改，也看不到这些。小点和次序在设计的 §6。

再验证（AUTH-007）这次不施工：Dispatcher 现在还没有这一步。它是身份认证 M1 切片 4 的第三批，负责人 2026-12-28 定在这个页面后面；AUTH-007 里别的端点也是一样，到时一起声明。不为它登记豁免：GOVERNANCE-015 是申请 Implementation Accepted 时的要求，超管和身份认证都没有申请过；这是蓝图自己排在后面、还没有开工的一步，不是做好了又偏离。

---

## 8. 分级、风险与回滚

- **根、超管为什么是 Minor**：都是新增，原来能做的照旧能做。LAYER-016 本来就许运维模块经 operational SPI 读 Runtime 的运维状态，LAYER-018 写明新加的要经 Root RFC，走的就是这条路；根的 A、S 红线和超管的 SA 红线一条不改。
- **身份认证、前端为什么是 Patch**：身份认证只跟着超管 AUTH-007 补几个字，端点清单本来就只在 AUTH-007 一处；前端只改继承的根版本。
- **多租户为什么是 Major**：T-3 原来只许一条路，现在许两条，这是改了红线的意思。根 §12.2（GOVERNANCE-008）把它算作 Major，兼容代际加 1。
  - 迁移计划：没有人要改。原来许的照旧许，没有代码、数据或插件依赖 T-3 的旧写法。
  - 公示期：从本草稿推上 main（2026-12-27）到发布为止，不另设等待，做法同 RFC-013 §5。理由也一样：没有仓外的调用方。
- **风险一，载荷里会有患者信息**：个人和健康信息默认遮掉，没有标分类的也遮，有内容权限的人也看不到；另外有单独的权限，一次一条，每次留记录，没有批量导出。分类是写插件的人标的，把姓名标成 `operational` 就会显示出来，所以评审业务插件时要看分类标得对不对。平台现在只有超管一个角色，两个权限它都有；要让管运维的人连遮过的内容也看不到，得先有第二个角色。
- **风险二，控制台里混进别人的脚本**：平台现在的旧登录把令牌放在网页脚本读得到的地方（EX-2026-002）。这个页面排在切片 4 第二批部署以后才做，那时旧登录已经删掉，浏览器里没有令牌，偷不走。剩下的是：管理员开着页面时，混进来的脚本能做他能做的事，也就能看消息；敏感的成员遮着，每次看都有记录。
- **风险三，查询拖慢数据库**：每次最多 100 条，有时限；不加索引。业务量大了以后，按类型或时间找会变慢，到时再定。
- **迁移**：两个权限和它们的授予。**回滚**：代码退回旧镜像即可，多出来的几行没有代码读。蓝图层面的回滚要新的 RFC（根 GOVERNANCE-009）。

---

## 9. 没有选的

| 方案 | 为什么不选 |
|---|---|
| 让运行时提供一个内部契约，T-3 就一字不动 | 代码还少一点，但内部契约只能由带描述文件的插件或运维模块提供，要改**根**的红线 A-26 和 HOST-021，动得更重 |
| 让平台审计或别的插件用内部契约提供 | 要让一个插件去读别的插件的发件表，违反数据归属 |
| 看列表不记审计，只记看内容 | InterSystems IRIS 是这样，但要放松红线 T-3 |
| 有内容权限的人看全文，不遮 | InterSystems IRIS 用一项内容权限来管。我们的根写着敏感数据要脱敏（S-3、SECURITY-009），不遮就要放宽这两条。今天的四种载荷里没有要遮的，遮不遮看到的都一样；以后真要看全文，另走 RFC |
| 多租户按 Minor 发 5.2.0 | 没有人要改，兼容代际本来不必动；但根 §12.2 的字面是改了红线的意思就算 Major |
| 概况和内容在运行时各设一项特权 | 控制台两样都要，等于白分；要分的是人，用两个 permission 分 |
| 只给看事件，不给看命令 | 命令和事件在同一张表里，少看一半反而要多写条件；以后业务插件会用命令 |
| 控制台里带重放 | 会改数据，要另外的权限、原因和再验证；负责人 2026-12-27 定第一版只看 |
| 把现成的 Kafka 工具当成这一页 | 看不到哪个模块处理了、停下来的原因码（设计 §5） |

---

## 10. 审批

需要 architecture-committee、security、SRE 批准。批准范围：§2 的根 3.8.0，§3 的超管 5.2.0（连同 RFC-014 的五处）和身份认证 1.2.1，§4 的多租户 6.0.0，§5 的旧文字和补登记的字段，§6 的前端 1.2.7，和 §8 的分级与公示期。

| 角色 | 记录 | 批准时间 |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-29:rfc-022:architecture-committee` | `2026-12-29T07:30:07+09:00` |
| security | `user-authorization:2026-12-29:rfc-022:security` | `2026-12-29T07:30:07+09:00` |
| sre | `user-authorization:2026-12-29:rfc-022:sre` | `2026-12-29T07:30:07+09:00` |

批准人：`jsq`。负责人 2026-12-29 07:30 在做这个页面的会话里答"批准"（标准链路收尾方案 §10.360 第 8 项，D423）。问的是新一版里根、超管、多租户、身份认证、前端五份蓝图的改动，写明了包括放宽"平台跨租户看东西只许走一条路"那条红线。负责人当时看到的是这份概述，和当天 03:30 发的示意图：五份蓝图要改的句子都在图里；RFC-014 只写了名字和一句话，GOVERNANCE-031 的裁决表没有列。
