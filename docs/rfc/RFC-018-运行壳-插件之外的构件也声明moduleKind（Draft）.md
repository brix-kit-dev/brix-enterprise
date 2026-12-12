# RFC-018：插件之外的构件也声明 moduleKind（Draft）

> **文档类型**：RFC（根蓝图 Minor 修订的提案）
> **状态**：已批准（2026-12-06，architecture-committee、security、SRE，决定记录 `user-authorization:2026-12-06:rfc-018`；方案 a）。2026-12-06 负责人按推荐批准[标准链路收尾方案](../v3.3.0-运行壳-标准链路收尾-设计方案.md) §10.160 的 D203～D209，本 RFC 按 D206 起草，方向照 §10.152 第 6 项的建议。条款已并入根蓝图 v3.5.0 的红线 A-14 与 MANIFEST-033，2026-12-06 生效（标准链路收尾方案 §10.168）；按 §3 施工在待办行"A-14 的 RFC 有结论时"，完成前插件模块和运维模块之外的构件还没有声明 moduleKind，由过渡期豁免 EX-2026-017 覆盖。本文是决策背景，**不指导施工**，施工依据是 ACTIVE 根蓝图
> **起草日期**：2026-12-06
> **依据基线**：runtime-shell 3.4.0（ACTIVE 根蓝图）；identity-auth 1.1.0、frontend 1.2.2、multi-tenant 5.1.4、super-admin 5.0.0（ACTIVE）
> **来源**：标准链路收尾方案 §10.152（D196～D202）第 6 项，§10.160（D206），§10.162，§11.1 单向门队列第 25、26 项，待办"A-14 的 RFC 有结论时"
> **拟修订**：根蓝图红线 A-14（改写）；§5.2 新增 `BRX-RS-MANIFEST-033`（插件之外的 JVM 构件的 kind 表和写法）；附录 A `moduleShape` 补三项。随 RFC-016 进 3.5.0，Minor，`compatibilityEpoch` 保持 1；四份专项的条文不受影响

本文沿用根蓝图的 RFC 2119 关键词约定。

---

## 0. 结论

1. A-14 的范围写明：Brix 自有、带 Java 主代码的 JVM 构件。pom 打包的父 POM、聚合 POM、BOM，和没有 Java 主代码的模块（只有测试，或只带资源）不声明。前端包（npm）的分类交给前端专项；插件的 UI 模块照旧是插件模块（MANIFEST-005）。
2. 插件之外的 JVM 构件按一张新表声明 kind（新增 MANIFEST-033）：`runtime-api`（L2A）、`runtime`（L2B 运行时）、`platform-library`（`platform-commons` 里的平台库）、`adapter`（L2C）、`host`（L3）、`devtool`（构建、测试和运维工具，不进 Host）。
3. 每个构件只在一处声明：插件模块在插件清单的 `modules[]`（MANIFEST-001、MANIFEST-003），运维模块在 descriptor（HOST-014），其余写 POM 属性 `brix.moduleKind`。插件模块和运维模块不写这个属性；一个构件写了两处或一处也没写，门禁失败。
4. 门禁：两仓的守卫档案门禁（第 25 项）扩到这些构件，按 kind 核对它跑的档案；还没有档案的 kind 只核对声明。A-14 的证明门禁写成"插件清单、descriptor、POM 属性 + artifact graph"。
5. 发布：推荐随 RFC-016 进根 3.5.0。施工（brix 32 个、企业仓 2 个 Host 的 POM 写属性，企业仓删去 `shared-events`，门禁扩展，治理模块对齐）在待办"A-14 的 RFC 有结论时"（D206）；3.5.0 生效到施工完成之间登记一条过渡期豁免（§4）。这些构件在 3.4.0 下本来就没有声明，因为根没说写在哪。

---

## 1. 背景

### 1.1 现状（2026-12-06）

- 根 3.4.0 的 A-14："每个 Brix 自有模块 artifact MUST 声明 moduleKind，第三方依赖不适用；命名 MUST NOT 作为唯一分类依据"，证明门禁是"Manifest Schema + artifact graph"。根只规定了两种模块的写法：插件模块写在插件清单的 `modules[]` 里（MANIFEST-001，清单 Schema 的 kind 有 `plugin-api`、`plugin-core`、`plugin-server`、`shared-contract`、`ui-web`、`ui-mobile`），运维模块写在 `platform-operational.yaml` 里（HOST-014）。附录 A 的 `moduleShape` 里，kind 也只有 `backendRequiredKinds` 和 `platformOperationalKind`。适配器、运行时、`platform-commons` 的库、Host 和工具没有 kind 名，也没有地方写。
- 两仓的 Maven 模块（`packages/` 下每个 `pom.xml`，不算模板）：

  | 仓库 | 插件模块（清单） | 运维模块（descriptor） | 旧插件模块（EX-2026-015 的清单） | 带主代码、没有 kind | 没有 Java 主代码的 jar | pom 打包 | 合计 |
  |---|---|---|---|---|---|---|---|
  | brix | 14（6 份清单） | 2 | — | 32 | 2 | 7 | 57 |
  | 企业仓 | 6（2 份清单） | — | 30 | 3 | 2 | 15 | 56 |

- brix 那 32 个按目录分：
  - 适配器 16 个（`infra-adapter-*`）：10 个跑 `adapterProfile()`；config、email-smtp、identity-provider、outbox、persistence-jpa、resilience 6 个什么档案都不跑。
  - `platform-commons` 的库 8 个（platform-auth-reactive、platform-auth-servlet、platform-common、platform-common-starter、platform-config、platform-gateway、platform-notification、platform-observability）：都跑 `commonsProfile()`。
  - `runtime-sdk` 下 4 个：runtime-sdk-api 跑 `sdkProfile()`；runtime-orchestrator、runtime-manifest、runtime-contract-generator 不跑。
  - 工具 4 个（architecture-guard、architecture-governance、clean-baseline-scan、key-export-tool）：都不查自己的类（architecture-guard 的测试调用档案，是拿样例类测规则本身）。
- 企业仓那 3 个：host-shell-embedded、host-shell-standalone 跑 `hostProfile()`；`shared-events` 不跑，25g 之后也没有用户。
- 部署中的主机 jar（25g）里有 11 个适配器（其中 email-smtp、identity-provider、outbox、persistence-jpa 不跑档案）、runtime-sdk-api、runtime-orchestrator、runtime-manifest 和 4 个平台库（platform-common、platform-common-starter、platform-notification、platform-auth-servlet），没有一个工具。
- 平台库没有统一的层：插件 server platform-tenant 编译期导入 platform-common 的类，platform-notification 被适配器 email-smtp 和 Host 依赖。根只要求 `platform-commons` 的每个模块自己声明 layer（LAYER-008）。
- 守卫的档案入口有 `pluginProfile()`、`pluginApiProfile()`、`coreProfileV2()`、`operationalProfile()`、`adapterProfile()`、`hostProfile()`、`sdkProfile()`、`commonsProfile()`，L2B 运行时和工具没有档案。哪个模块跑哪个档案，由模块自己的测试选；第 25 项的门禁只核对插件模块和运维模块，因为只有它们的 kind 能从元数据读到。
- brix 的治理模块自己定了 11 种 kind，其中 `platform-capability`、`runtime-capability`、`adapter`、`host` 根里没有；它的清点 `ArtifactInventoryBuilder` 读 POM 属性 `brix.moduleKind`（和 `package.json` 的 `moduleKind`），可以要求 Brix 构件必须写，但两仓没有一个 POM 写，也没有门禁调用它（只有它自己的测试）。
- 前端：`packages/` 下 brix 45 个、企业仓 38 个 `package.json`，没有一个声明 kind。两仓的插件清单都没有列 UI 模块（企业仓 app-tenant 有 `tenant-ui-web`、`tenant-shared`，它的清单只列了三个后端模块），清单 Schema 的模块坐标也只有 Maven 的写法。

### 1.2 为什么这样定

- **为什么补 kind，不收窄 A-14**：收窄到插件模块和运维模块，适配器、运行时、Host 选哪个档案就只能靠各自的测试自觉，门禁看不见；那 6 个没跑档案的适配器就是这样漏的。补上 kind，门禁就能对每个构件按元数据核对档案（MANIFEST-009）。
- **为什么写 POM 属性**：属性跟着构件走，发布出去的 POM 里就有；不用构建就能从 artifact 图读到，和第 25 项的 POM 门禁一样；不用新的文件格式和 Schema；治理模块已经按它读。插件模块和运维模块已有唯一的源（MANIFEST-003、HOST-014），所以不许它们再写属性，免得出现第二份。备选：每个构件放一份 `META-INF/brix/module.yaml`（要新格式、新 Schema，构建后才读得到）；每个仓库一份总表（不跟着构件走，会和 POM 对不上）。
- **为什么是这六种**：§3.2 的 L2A、L2B 运行时、L2C、L3 各一种；`platform-commons` 里既不是插件也不是运维模块的库单列一种，它们的层照 LAYER-008 各自声明，kind 不替它们定层（§1.1：现在的平台库分不进同一层）；外加不进 Host 的工具。名字照模块的角色起；已有档案的 kind，名字对得上档案。
- **为什么不管没有主代码的模块**：kind 是用来选规则的，pom 打包的模块和没有 Java 主代码的模块没有代码可查。
- **为什么前端交给前端专项**：前端包的分层规则在前端专项里（FE-LAYER），它们的 kind 也该在那里定，与后端同样按层；插件的 UI 模块仍是插件模块，列在插件清单里。清单怎样写 npm 包的坐标，单独排进队列（方案 §11.1 第 31 项）。

### 1.3 要改的现文

| 位置 | 现文 |
|---|---|
| §11.1 A-14 | "每个 Brix 自有模块 artifact MUST 声明 moduleKind，第三方依赖不适用；命名 MUST NOT 作为唯一分类依据" |
| §5.2 | 只有插件模块的 kind 表（MANIFEST-005） |
| 附录 A `moduleShape` | kind 只有 `backendRequiredKinds`、`platformOperationalKind` |

### 1.4 不改的现文

| 位置 | 为什么不改 |
|---|---|
| MANIFEST-001、MANIFEST-003、MANIFEST-005 | 插件模块照旧写在清单的 `modules[]` 里 |
| HOST-014 | 运维模块照旧写在 descriptor 里 |
| MANIFEST-009 | 照旧按元数据判定；本 RFC 让每个构件都有元数据可读 |
| LAYER-008 | 要 `platform-commons` 每个模块声明 owner、layer 和提供的 Capability/平台服务，也没说写在哪。`platform-library` 只说它是平台库，不定层；owner、layer 和服务写在哪，随施工那一行另定 |
| 四份专项 | 条文不涉及插件之外的构件；只改继承的根版本（D205） |

---

## 2. 根蓝图的修订（写入 3.5.0）

§11.1 红线表的 A-14 改为：

> | A-14 | 每个 Brix 自有、带 Java 主代码的 JVM 构件 MUST 在且只在一处声明 moduleKind：插件模块在插件清单的 `modules[]`（MANIFEST-001），运维模块在 descriptor（HOST-014），其余构件在 POM 属性 `brix.moduleKind`（MANIFEST-033）；第三方依赖不适用；命名 MUST NOT 作为唯一分类依据。前端包按前端专项分类 | 插件清单 Schema、descriptor Schema、POM 属性 + artifact graph | CI 阻断 |

§5.2 在 MANIFEST-010 之后新增一条：

> [BRX-RS-MANIFEST-033] 插件模块和运维模块之外，Brix 自有、带 Java 主代码的 JVM 构件按下表声明 `moduleKind`，写在构件 POM 的属性 `brix.moduleKind` 里，且只写在那里；插件模块和运维模块 MUST NOT 写这个属性。pom 打包的父 POM、聚合 POM、BOM，和没有 Java 主代码的模块不声明。每种 kind 由 Guard 给一套规则，门禁按声明的 kind 核对构件跑的规则；还没有规则的 kind 只核对声明。
>
> | `moduleKind` | 层 | 是什么 |
> |---|---|---|
> | `runtime-api` | L2A | 插件与运行时之间的契约（LAYER-005） |
> | `runtime` | L2B | 运行时的实现：插件容器、Capability 注册、Query/Command Gateway、Outbox/Inbox 协调、清单解析等（LAYER-006） |
> | `platform-library` | 照 LAYER-008 各自声明 | `platform-commons` 里的库，不是插件，也不是运维模块 |
> | `adapter` | L2C | 基础设施适配器（LAYER-007） |
> | `host` | L3 | Host 装配（LAYER-003） |
> | `devtool` | — | 构建、测试和运维用的工具；Host MUST NOT 打包它们 |

附录 A 的 `moduleShape` 补三项：

> ```yaml
>     otherJvmKinds: [runtime-api, runtime, platform-library, adapter, host, devtool]
>     kindDeclaration:
>       plugin: plugin-manifest.modules
>       platformOperational: platform-operational.yaml
>       otherJvm: pom-property brix.moduleKind
>     kindNotDeclared: [pom-packaging, no-java-main-code]
> ```

同一版里根的其他改动随 RFC-016 §2：文首的版本、§12.2 首段那句补上"插件之外的构件也声明 moduleKind，RFC-018"、`CHANGELOG-runtime-shell.md` 的 v3.5.0 一节加一条。

---

## 3. 施工

都在待办"A-14 的 RFC 有结论时"（D206，不在第 26 项）：

| 内容 | 要等什么 |
|---|---|
| brix 32 个、企业仓 2 个 Host 的 POM 写 `brix.moduleKind`（按 §1.1 的分法：16 个 `adapter`、8 个 `platform-library`、runtime-sdk-api 是 `runtime-api`、runtime-orchestrator 和 runtime-manifest 是 `runtime`、runtime-contract-generator 和 4 个工具是 `devtool`、2 个 `host`）。主机 jar 里内嵌 jar 的 POM 会变，按部署规则做一次性回归后部署 | 本 RFC 批准 |
| 企业仓删去 `shared-events`（25g 之后没有用户；待办"回到 5.1.3 主线时"那一条一起收掉） | 本 RFC 批准 |
| 两仓门禁：每个带主代码的模块恰有一处 kind，kind 在根的表里，跑该 kind 的档案（`runtime`、`devtool` 只核对声明）；插件模块、运维模块写了属性就失败；Host 依赖 `devtool` 就失败 | 3.5.0 ACTIVE |
| 6 个没跑档案的适配器改跑 `adapterProfile()`；不过的，届时调查，能修的修，修不了的按类冻结 | 3.5.0 ACTIVE |
| 治理模块：`ModuleKind` 对齐根里的 kind（MANIFEST-005、MANIFEST-033 两张表和 `platform-operational`）；需求登记表 `requirements.registry.yaml` 对齐根的 A-x 表或删去（RFC-017 的 A-28 一起） | 本 RFC 批准 |
| LAYER-008 的 owner 和提供的服务写在哪 | 本 RFC 批准后另定 |

档案与 kind 的对应（Guard 维护，门禁据此核对）：`runtime-api` → `sdkProfile()`，`platform-library` → `commonsProfile()`，`adapter` → `adapterProfile()`，`host` → `hostProfile()`；`runtime`、`devtool` 暂无。

---

## 4. 治理与版本

| 文档 | 下一版 | 类型 | 本 RFC 带来的改动 |
|---|---|---|---|
| 根 runtime-shell | 3.5.0（与 RFC-016 同一版） | Minor，`compatibilityEpoch` 保持 1 | §2 |
| identity-auth、frontend、multi-tenant、super-admin | 1.1.1、1.2.3、5.1.5、5.0.1（D205） | Patch | 无，只改继承的根版本 |

为什么是 Minor：根 §12.2 把"新增向后兼容 Capability/Manifest/红线"算作 Minor。本 RFC 给 A-14 补上写法和 kind 表：

1. 不改分层、生命周期、通信和数据所有权；插件作者写的清单不变；
2. A-14 本来就要每个构件声明 kind，本 RFC 只是说清写在哪、哪些构件不用写；
3. 加的是一个 POM 属性，不进运行时；
4. 有先例：RFC-001 把新增的约束算作 Minor（RFC-001 §10），RFC-016 同理。

施工按 D206 在第 26 项之外，审批时三选一：

| 方案 | 做法 | 代价 |
|---|---|---|
| a（推荐） | 整份进 3.5.0；26h 登记过渡期豁免：在施工完成之前，§3 列的 35 个构件没有声明 kind（brix 32 个、企业仓 2 个 Host 和 `shared-events`），门禁照旧只核对插件模块和运维模块。补偿控制：这些构件都在两仓之内，没有仓外的使用方；21 个已跑与其角色相符的档案（10 个适配器、8 个平台库、runtime-sdk-api、2 个 Host）。施工完成时移除豁免 | 多一条豁免，有到期日 |
| b | 等施工完成后的下一个根版本 | 要多发一次根版本，四份专项又要各出补丁版 |
| c | 施工排在 26h 之前，另成一点（两仓，一次部署），整份进 3.5.0，不用豁免 | 3.5.0 晚一些；施工不在第 26 项，要负责人另排 |

审批结果（2026-12-06，D210）：整份进 3.5.0，取方案 a（负责人答"三份都收"，方案按推荐，26f 收尾时负责人确认）。

整份不进 3.5.0 也可以（D206：没定的不挡 3.5.0），那样 A-14 照旧没有写法。

按 §12 的做法登记：先写出候选稿，在 lock 中登记为不指导施工的 CANDIDATE；architecture-committee、security、SRE 批准后，登记哈希、commit 和批准记录。

---

## 5. 兼容性、迁移与回滚

- **兼容性**：插件作者写的清单和代码不变。Brix 自己的构件多一个 POM 属性；主机运行不读它。
- **迁移**：施工时给 34 个 POM 写属性、删 `shared-events`（§3）。企业仓 30 个旧插件模块照旧在 EX-2026-015 的清单里，主线迁到插件清单时退出。
- **回滚**：属性可以删，门禁可以退回只核对插件模块和运维模块。蓝图层面的回滚要新的 RFC（GOVERNANCE-009）。本 RFC 未批准时，根 3.4.0 的 A-14 保持原样。

---

## 6. 审批

需要 architecture-committee、security、SRE 批准。批准范围是 §2 的根 3.5.0 修订、§4 的版本类型和方案选择。批准记录写入本文状态行和 lock。

| 角色 | 记录 | 批准时间 |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-06:rfc-018:architecture-committee` | `2026-12-06T15:01:10+09:00` |
| security | `user-authorization:2026-12-06:rfc-018:security` | `2026-12-06T15:01:10+09:00` |
| sre | `user-authorization:2026-12-06:rfc-018:sre` | `2026-12-06T15:01:10+09:00` |

批准人：`jsq`。负责人 2026-12-06 答"三份都收"，方案按推荐取 a（标准链路收尾方案 §10.165，D210）。
