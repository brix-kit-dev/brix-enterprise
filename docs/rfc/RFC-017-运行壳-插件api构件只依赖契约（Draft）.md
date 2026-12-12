# RFC-017：插件 api 构件只依赖契约（Draft）

> **文档类型**：RFC（根蓝图 Minor 修订的提案）
> **状态**：已批准（2026-12-06，architecture-committee、security、SRE，决定记录 `user-authorization:2026-12-06:rfc-017`；方案 a）。2026-12-06 负责人按推荐批准[标准链路收尾方案](../v3.3.0-运行壳-标准链路收尾-设计方案.md) §10.160 的 D203～D209，本 RFC 按 D206 起草，方向照 §10.146 第 6 项的建议。条款已并入根蓝图 v3.5.0 的 MANIFEST-006、MANIFEST-032 与红线 A-28（LAYER-004、LAYER-005 各补一句），2026-12-06 生效（标准链路收尾方案 §10.168），EX-2026-014 随之补上 MANIFEST-032 与 A-28；L2A 的标记按 §3 在待办行"RFC-017 有结论时"施工，完成前 L2A 没有标记，守卫按包名和类名列出运行时一侧，由过渡期豁免 EX-2026-016 覆盖。本文是决策背景，**不指导施工**，施工依据是 ACTIVE 根蓝图
> **起草日期**：2026-12-06
> **依据基线**：runtime-shell 3.4.0（ACTIVE 根蓝图）；identity-auth 1.1.0、frontend 1.2.2、multi-tenant 5.1.4、super-admin 5.0.0（ACTIVE）
> **来源**：标准链路收尾方案 §10.146（D190～D195）第 6 项、§10.147～§10.151，§10.152（D202）、§10.155、§10.159，§10.160（D206），§11.1 单向门队列第 24、25、26 项
> **拟修订**：根蓝图 `BRX-RS-MANIFEST-006` 的约束一栏；`BRX-RS-LAYER-004`、`BRX-RS-LAYER-005` 各补一句；新增 `BRX-RS-MANIFEST-032`（`plugin-api` 的依赖闭合清单）和红线 A-28。随 RFC-016 进 3.5.0，Minor，`compatibilityEpoch` 保持 1；四份专项的条文不受影响

本文沿用根蓝图的 RFC 2119 关键词约定。

---

## 0. 结论

1. `plugin-api` 的依赖写成闭合清单（新增 MANIFEST-032）：源码只依赖 JDK 的 `java` 包、L2A 的契约类型和本模块的类型；框架和其他库都不许，只提供注解的库也算；构件在 test 以外只依赖 L2A 的构件；资源只有 `META-INF/brix` 下的契约描述，不登记 ServiceLoader provider，不带框架的自动装配。依赖按类自己写出来的判定，注解成员没写出来的缺省值不算。除资源的清单外，两仓的守卫和门禁已经在查（第 24、25 项），根把它写明；资源的清单两仓存量 0。
2. `plugin-api` 不依赖别的插件的任何构件，包括它们的 `plugin-api`。契约引用另一个插件的 Schema 时，把该 Schema 放进本模块的契约源，生成器在本模块生成类型，构件自包含。消费别的插件生成的公共契约的是 `plugin-core`、`plugin-server`（§3.2、LAYER-004 补一句）。
3. L2A 以机器可读的方式标出它的契约类型，没有标出的都是运行时类型；Guard 按标记判定，不再自己列运行时类型（LAYER-005 补一句）。推荐打标记、不分包：L2A 只加不改，插件一个 import 都不用动。
4. 红线 A-28：上面三条的证明门禁，CI 阻断。
5. 发布：推荐随 RFC-016 进根 3.5.0。第 1、2 条没有新的存量；企业仓已冻结的存量照旧留在 EX-2026-014，ruleIds 补上 MANIFEST-032、A-28。第 3 条要改 L2A 和守卫（brix），施工在待办行（D206）；从 3.5.0 生效到施工完成，登记一条过渡期豁免，先例是 RFC-013 与 EX-2026-005（§4）。

---

## 1. 背景

### 1.1 现状（2026-12-06）

- 根 3.4.0 给 `plugin-api` 的约束只有一句："零实现、零框架运行期依赖，MUST NOT 依赖 core/server/adapter 或其他实现"。没说"框架"指什么，只有注解的库算不算；也没说 api 能不能依赖别的插件的契约。§3.2 的 L1 一行许插件依赖"生成的公共契约"，LAYER-004 说消费别的插件的生成物不等于许直接调用，两处都没分 api 和 core、server。
- 第 24 项（D190～D192，方案 §10.146～§10.151）给 api 一个档案 `pluginApiProfile()`，即插件档案加两条规则：
  - `ApiContractRule.onlyContractTypes()`：只许 JDK 的 `java` 包、L2A（`io.runtime.sdk`）和本模块的类，其余一律拦，包括只有注解的库、Lombok 留在字节码里的 `@lombok.Generated`、JDK 的 `javax` 包和别的插件的类。注解按类自己写出来的算（类型和写出来的值），成员缺省值不算。
  - `ApiContractRule.noRuntimeSide()`：不许 L2A 的运行时一侧。守卫自己列了 7 个包（`plugin`、`internalcontract`、`capability.registry`、`context`、`support`、`host`、`tracing`）、2 个注解（`@Module`、`@EventHandler`），外加 `capability` 包里除 `TenantTarget` 以外的接口。
- 第 25 项（D202，方案 §10.155、§10.159）加了构件一层的门禁，brix 是 `RepositoryGuardProfilesTest`，企业仓是 `scripts/check_guard_profiles.py`：api 模块的 pom 和往上每一层父 pom，在 test 以外只许依赖 `io.brix:runtime-sdk-api`；api 和 core 模块不许带 `META-INF/services`、`spring.factories` 和 `META-INF/spring/` 下的登记文件。
- 存量：
  - brix 5 个 api 模块（platform-audit-api、platform-auth-api、platform-tenant-api、sample-orders-api、sample-shipping-api）和脚手架的 api 模板，两条规则和两项门禁都通过。
  - 企业仓 12 个 api 模块里，10 个模块 62 个类用了 Lombok、Bean Validation、Swagger、Jackson 的注解；12 个模块的 pom 和父 pom 为这些库声明了 35 项依赖（含父 pom 给每个模块的 provided Lombok）。都按类、按模块冻结，登记在 EX-2026-014（到期 2027-02-28；退出条件是主线把这些插件的契约改为由 Schema 生成，请求校验交给 Dispatcher）。
  - 两仓没有一个 api 依赖别的插件的构件。
- api 的类现在用到的 L2A 类型（按源码的 import）：brix 是 `query` 包的 `ContractSchema`、`GeneratedContractConstants`、`QueryType`，`command` 包的 `CommandType`，`capability` 包的 `TenantTarget`（sample-orders-api 的内部契约命令实现它）；企业仓是 `event` 包的 `IntegrationEvent`、`DomainEvent`、`SchemaVersion`，`page` 包的 `Page`、`PageRequest`。
- L2A（`runtime-sdk-api`）有 17 个包、154 个顶层类型。契约一侧和运行时一侧大多分在不同的包里，有两个包混放：
  - `capability` 包 73 个类型：46 个接口（Capability 接口、句柄、主体等，以及内部契约命令要实现的 `TenantTarget`），27 个类、记录和枚举（值类型、异常等）。
  - `annotation` 包：`@Module`、`@EventHandler` 是旧的运行时入口，`@Since`、`@InternalApi` 是给工具和读者的标记。

  守卫只能按包名加类名去列。L2A 新加一个运行时的包或类型，守卫不跟着改，api 就能用它。
- 契约生成器（`runtime-contract-generator`）只认本模块契约源里的 Schema：`$ref` 指向的 `brix://schemas/<插件>/<名字>/<版本>` 不在本模块的 `META-INF/brix/schemas` 下，生成就失败（"no schema … in this module"）。生成的记录只用 `java.*` 和 L2A（方案 §10.146 第 3 项）。

### 1.2 为什么这样定

- **框架为什么连注解也不许**：Schema 是契约唯一的源，Java、TypeScript、Kotlin 的 DTO 都由它生成（§9.1）；请求在 Dispatcher 里按 Schema 校验（§5.4 的拦截链、MANIFEST-024）。api 里的 Bean Validation、Jackson、OpenAPI 注解是第二份契约，会与 Schema 走样。api 是别的插件编译所依赖的构件，它带的每一项依赖都会传给所有调用方，只有注解的库也一样。
- **为什么不许依赖别的插件的 api**：一个契约里露出另一个插件的类型，两个插件的契约版本就绑在一起：B 出主版本，A 也得出主版本；A 的调用方还得解析 B。各插件只发布自己的契约，引用别人的 Schema 时在本模块生成自己的类型、自己决定什么时候跟进对方的新版本，这是契约设计的常规做法；现在的生成器也只这样做。`plugin-core`、`plugin-server` 照旧可以依赖别的插件生成的公共契约（§3.2、LAYER-004）。
- **为什么要 L2A 打标记**：哪些类型可以写进契约，L2A 的作者最清楚，标记就放在类型旁边，只有一处。没标出的缺省不算契约类型，L2A 新加的类型先关着。守卫自己列运行时一侧，是两个地方各记一份，新加的类型缺省是放行的。
- **为什么打标记、不分包**：分包要把 `TenantTarget` 等类型挪出 `capability` 包，L2A 的二进制兼容就破了，实现它的插件都得改 import。打标记只加不改；按包标的，一个包标一次。

### 1.3 要改的现文

| 位置 | 现文 |
|---|---|
| MANIFEST-006 约束一栏 | "零实现、零框架运行期依赖，MUST NOT 依赖 core/server/adapter 或其他实现" |
| LAYER-004 | "插件消费另一个插件的 generated contract artifact 不等于允许直接调用。生成物 MUST 只含 Schema 派生 DTO/客户端接口，不含 provider 实现。" |
| LAYER-005 | 写了 L2A 不含什么，没写 L2A 要区分契约类型和运行时类型 |
| §11.1 红线表 | A-1～A-27 没有一条管 `plugin-api` 的依赖 |

### 1.4 不改的现文

| 位置 | 为什么不改 |
|---|---|
| §3.2 L1 一行 | 插件照旧 MAY 依赖生成的公共契约；消费方是谁写在 LAYER-004 补的一句里 |
| MANIFEST-007、MANIFEST-008 | core、server 的依赖白名单另有待办（"主线第一个新插件开工前"，D202），不在本 RFC |
| MANIFEST-009 | 判定依据照旧是元数据、artifact 图和包规则；L2A 的标记也是元数据 |
| MANIFEST-024 | Schema 到 DTO 的生成映射 MAY 在 `plugin-api` 或 `plugin-server`，不变 |
| 四份专项 | 条文不涉及 `plugin-api` 的依赖；只改继承的根版本（D205） |

---

## 2. 根蓝图的修订（写入 3.5.0）

§5.2 表里 `BRX-RS-MANIFEST-006` 的约束一栏改为：

> 零实现、零框架运行期依赖，依赖是闭合清单（MANIFEST-032）；MUST NOT 依赖 core/server/adapter 或其他实现

表后新增一条：

> [BRX-RS-MANIFEST-032] `plugin-api` 的依赖是闭合清单：
>
> 1. 源码 MAY 只依赖 JDK 的 `java` 包、L2A 的契约类型和本模块的类型。框架和其他库 MUST NOT 依赖，只提供注解的库也算，如 Bean Validation、Jackson 和 OpenAPI 的注解、Lombok 留在字节码里的标记；JDK 的 `javax`、`jdk` 包不在清单内。请求由 L2B 按 Schema 校验（§5.4、MANIFEST-024），契约类型上不写校验注解；
> 2. L2A 的契约类型是 L2A 标为契约的类型（LAYER-005），即发布契约要用到的类型，如 Query、Command、Event 的类型与 Schema、生成的客户端入口、分页，以及内部契约命令的目标租户。插件 SPI 及其上下文、内部契约的 provider 绑定、Capability 接口及其句柄和注册表、Host 和调用度量是运行时类型，`plugin-api` MUST NOT 依赖；
> 3. `plugin-api` MUST NOT 依赖其他插件的任何构件，包括它们的 `plugin-api`。契约引用另一个插件的 Schema 时，把该 Schema 放进本模块的契约源，由生成器在本模块生成类型，构件自包含；
> 4. 构件在 test 以外的范围 MUST 只依赖 L2A 的构件。构件里的资源只有契约描述（`META-INF/brix` 下的 Schema 和 Query、Command、Event 的描述），MUST NOT 登记 ServiceLoader provider，MUST NOT 带框架的自动装配；
> 5. 依赖按类自己写出来的判定：注解算它的类型和写出来的值，注解成员没有写出来的缺省值不算。

`BRX-RS-LAYER-004` 末尾补一句：

> 消费方是 `plugin-core`、`plugin-server`；`plugin-api` MUST NOT 依赖其他插件的构件（MANIFEST-032）。

`BRX-RS-LAYER-005` 末尾补一句：

> L2A MUST 以机器可读的方式（包或类型上的标记）标出可供 `plugin-api` 使用的契约类型；没有标出的类型只供插件运行中的代码使用，新增类型缺省不是契约类型（MANIFEST-032）。

§11.1 红线表加一行：

> | A-28 | `plugin-api` MUST 只依赖 JDK 的 `java` 包、L2A 标出的契约类型和本模块；构件在 test 以外只依赖 L2A，MUST NOT 依赖其他插件的构件，MUST NOT 登记 provider 或带框架装配（MANIFEST-032） | artifact graph（模块及各级父 POM 的依赖）+ bytecode 扫描（按 L2A 的契约标记，按类自己写出来的依赖）+ 资源扫描 | CI 阻断 |

勘误（2026-12-06，26f，负责人确认）：附录 A 的 `redlineGovernance.sets` 是 A-x 红线的机器可读登记（GOVERNANCE-002），A 组的范围随 A-28 从 `end: 27` 改为 `end: 28`，否则根自相矛盾。本节原来漏写这一处，候选稿一起改（标准链路收尾方案 §10.165）。

同一版里根的其他改动随 RFC-016 §2：文首的版本、§12.2 首段那句补上"`plugin-api` 只依赖契约，RFC-017"、`CHANGELOG-runtime-shell.md` 的 v3.5.0 一节加一条。

---

## 3. 施工

| 内容 | 什么时候 | 要等 3.5.0 吗 |
|---|---|---|
| MANIFEST-032 第 1、3、5 项，第 4 项的依赖和登记文件，A-28 的大部分：两仓守卫和门禁已经在查（第 24 项 24b～24f，第 25 项 25c～25h） | 已完成 | — |
| EX-2026-014 的 ruleIds 补上 `BRX-RS-MANIFEST-032`、A-28 | 26h，与 3.5.0 一起生效 | 要 |
| L2A 标出契约类型（MANIFEST-032 第 2 项、LAYER-005）：`runtime-sdk-api` 加一个只有元数据的注解，标在契约一侧的包和混放包里的契约类型上；哪些类型标为契约，施工时与 L2A 的作者逐个定。守卫的两条规则改为 L2A 的类型只许标出的，删去自己列的运行时类型；两仓门禁的资源检查从"不许登记文件"改为"只许 `META-INF/brix` 下的契约描述"（MANIFEST-032 第 4 项，两仓存量 0：brix 4 个 api 模块的资源都在 `META-INF/brix` 的 `schemas`、`queries`、`commands`、`events` 下，platform-auth-api 和企业仓 12 个 api 模块没有资源；契约锁 `src/main/brix/contracts.api` 不进构件）；守卫的测试，本机和 CI 反证；企业仓用分支的守卫跑一遍 12 个 api 模块的测试 | 待办行"RFC-017 有结论时"（D206，不在第 26 项） | 加注解不用等；守卫和门禁收紧要等 |
| 过渡期豁免（选 §4 的方案 a 时） | 26h 登记，标记施工完成时移除 | 要 |
| brix 治理模块的需求登记表 `requirements.registry.yaml` 加 A-28 | 随待办"A-14 的 RFC 有结论时"：这张表登记了 A-1～A-27，但含义与根的 A-x 表对不上，那一行要整体理一遍 | — |

施工前后，插件作者实际写的不变：两仓 api 用到的 L2A 类型都在契约一侧（§1.1）。施工把"哪些是契约类型"从守卫挪到 L2A；守卫现在放行、施工后不再放行的，是混放包里没有契约用途的类型，如 `capability` 包的值类型、`@Since`、`security` 包，两仓 api 都没用到。

---

## 4. 治理与版本

| 文档 | 下一版 | 类型 | 本 RFC 带来的改动 |
|---|---|---|---|
| 根 runtime-shell | 3.5.0（与 RFC-016 同一版） | Minor，`compatibilityEpoch` 保持 1 | §2 |
| identity-auth、frontend、multi-tenant、super-admin | 1.1.1、1.2.3、5.1.5、5.0.1（D205） | Patch | 无，只改继承的根版本 |

为什么是 Minor：根 §12.2 把"新增向后兼容 Capability/Manifest/红线"算作 Minor。本 RFC 把 MANIFEST-006 没说清的写明，加了一条红线：

1. 不改分层、生命周期、通信和数据所有权；`plugin-core`、`plugin-server` 能依赖的不变；
2. 两仓守卫自第 24、25 项起已按这些查；企业仓的存量冻结在 EX-2026-014，退出条件不变；没有仓外的插件；
3. L2A 打标记只加不改，二进制兼容；
4. 有先例：RFC-001 把新增的约束算作 Minor（RFC-001 §10），RFC-016 同理。

LAYER-005 补的那句要改 L2A 和守卫才做得到，施工按 D206 在第 26 项之外。审批时三选一：

| 方案 | 做法 | 代价 |
|---|---|---|
| a（推荐） | 整份进 3.5.0；26h 登记过渡期豁免：在 L2A 标出之前，守卫照旧用自己列的运行时类型。补偿控制：`onlyContractTypes` 把 JDK、L2A、本模块之外的全拦；`noRuntimeSide` 拦已知的运行时一侧；两仓 api 用到的 L2A 类型都在契约一侧（§1.1）。标记施工完成时移除豁免 | 多一条豁免，有到期日 |
| b | 进 3.5.0，但 LAYER-005 那句和 MANIFEST-032 第 2 项的"L2A 标为契约"留到标记施工完成后的下一个根版本；3.5.0 里第 2 项只按用途定义契约类型 | 要多发一次根版本，四份专项又要各出补丁版 |
| c | 标记施工排在 26h 之前，另成一点，整份进 3.5.0，不用豁免 | 3.5.0 晚一点；施工不在第 26 项，与 D206 的"施工在待办行"不冲突，但要负责人另排 |

审批结果（2026-12-06，D210）：整份进 3.5.0，取方案 a（负责人答"三份都收"，方案按推荐，26f 收尾时负责人确认）。

整份都不进 3.5.0 也可以（D206：没定的不挡 3.5.0），那样守卫比根严的状态继续：根 §3.2 许插件依赖生成的公共契约，守卫不许 api 这样做。

按 §12 的做法登记：先写出候选稿，在 lock 中登记为不指导施工的 CANDIDATE；architecture-committee、security、SRE 批准后，登记哈希、commit 和批准记录。

---

## 5. 兼容性、迁移与回滚

- **兼容性**：插件作者能写的，与第 24、25 项之后守卫许的相同：api 里不写框架和库的注解，不依赖别的插件的构件。`plugin-core`、`plugin-server` 不受影响。L2A 打标记只加一个注解类型和若干标记，已编译的插件照常运行。
- **迁移**：brix 无。企业仓 10 个 api 模块的 62 个类和 35 项依赖照旧冻结，主线把契约改为由 Schema 生成时一起去掉（EX-2026-014 的退出条件）。
- **回滚**：守卫和门禁的回滚照第 24、25 项的记录。标记施工可以退回守卫自己列的清单。蓝图层面的回滚要新的 RFC（GOVERNANCE-009）。本 RFC 未批准时，根 3.4.0 的 MANIFEST-006 保持原样，守卫照现在的样子查。

---

## 6. 审批

需要 architecture-committee、security、SRE 批准。批准范围是 §2 的根 3.5.0 修订、§4 的版本类型和方案选择。批准记录写入本文状态行和 lock。

| 角色 | 记录 | 批准时间 |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-06:rfc-017:architecture-committee` | `2026-12-06T15:01:10+09:00` |
| security | `user-authorization:2026-12-06:rfc-017:security` | `2026-12-06T15:01:10+09:00` |
| sre | `user-authorization:2026-12-06:rfc-017:sre` | `2026-12-06T15:01:10+09:00` |

批准人：`jsq`。负责人 2026-12-06 答"三份都收"，方案按推荐取 a（标准链路收尾方案 §10.165，D210）。
