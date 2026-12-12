# RFC-016：实体映射只写可移植的元数据（Draft）

> **文档类型**：RFC（根蓝图 Minor 修订的提案）
> **状态**：已批准（2026-12-06，architecture-committee、security、SRE，决定记录 `user-authorization:2026-12-06:rfc-016`）。2026-12-06 负责人按推荐批准[标准链路收尾方案](../v3.3.0-运行壳-标准链路收尾-设计方案.md) §10.160 的 D203～D209，本 RFC 按 D203、D204 起草。条款已并入根蓝图 v3.5.0 的 DATA-024，2026-12-06 生效（标准链路收尾方案 §10.168）；按 §3 收紧守卫是单向门队列第 26 项的 26i，2026-12-06 完成（标准链路收尾方案 §10.170）：守卫 `noPersistenceApiOutsideWhitelist` 拦白名单注解上写明的 DATA-024 第 5 项列出的属性。两仓已经没有违反第 5、6 项的存量，EX-2026-013 冻结的类照旧按类放行，不需要过渡期豁免。本文是决策背景，**不指导施工**，施工依据是 ACTIVE 根蓝图
> **起草日期**：2026-12-06
> **依据基线**：runtime-shell 3.4.0（ACTIVE 根蓝图）；identity-auth 1.1.0、frontend 1.2.2、multi-tenant 5.1.4、super-admin 5.0.0（ACTIVE）
> **来源**：标准链路收尾方案 §10.137 第 4 项（D186）、第 6 项，§10.144 第 5 项，§10.160（D203～D209），§11.1 单向门队列第 26 项；[RFC-001](RFC-001-运行壳-持久化抽象与数据库可移植性（Draft）.md) §5.2
> **拟修订**：根蓝图 `BRX-RS-DATA-024`：改写第 1、3、4 项，新增三项，原第 5 项顺延为第 8 项。下一版 3.5.0，Minor，`compatibilityEpoch` 保持 1；四份专项只改继承的根版本，各出一个补丁版

本文沿用根蓝图的 RFC 2119 关键词约定。

---

## 0. 结论

1. 白名单注解上不写给数据库的原文：`columnDefinition`、`options`、`comment`、`check`（`CheckConstraint`），以及 `ForeignKey` 的 `foreignKeyDefinition`。列的数据库类型、注释、检查约束和外键定义只写在迁移里；映射里的列类型由 ORM 按 Java 类型和 DCP 的方言推出（D203 第 1 条）。
2. 长内容（文本、二进制）用 `Column` 的 `length` 表达，没有业务上限时写 `Integer.MAX_VALUE`。`Lob` 不进白名单。成块的文件 SHOULD 经 `StorageCapability` 存放（D203 第 2 条）。
3. 第 1 项的关联注解写成闭合清单，连同 D186 对可重复注解的容器、静态元模型和 `Sort` 内部类型的解释（D203 第 3 条）。
4. 白名单按类自己写出来的注解和属性值判定，注解成员的缺省值不算使用（D203 第 4 条）。
5. 版本：根 3.5.0，Minor，`compatibilityEpoch` 保持 1。identity-auth 1.1.1、frontend 1.2.3、multi-tenant 5.1.5、super-admin 5.0.1 只改继承的根版本（D204、D205，§4）。

---

## 1. 背景

### 1.1 现状（2026-12-06 调查，方案 §10.160 第 3 项）

调查是只读的，程序和输出在工具箱的 `templates/pq26-survey/`。范围是两仓 50 个跑插件档案的模块的主代码，按类自己写出来的注解和属性值算。

- 写给数据库的原文，只有 `columnDefinition` 有人写：
  - brix 5 个类 11 处。platform-identity 的 `PlatformAdmin` 有 `TEXT` 1 处。platform-tenant 的 `Tenant`、`BizUserProfile`、`Organization`、`TenantAuditLog` 有 `JSONB` 8 处，都另写了 `@JdbcTypeCode(SqlTypes.JSON)`；另有 `TEXT` 2 处。
  - 企业仓 6 个模块 13 个类 29 处：`TEXT` 23 处，`jsonb`/`JSONB` 6 处（identity-core 4 个类 5 处，partners-core 1 处）。这 6 处都另写了 `@JdbcTypeCode(SqlTypes.JSON)`。13 个类里有 8 个因别的原因冻结在白名单规则的清单里（EX-2026-013）。
  - `options`、`comment`、`check`、`foreignKeyDefinition` 两仓都没人写。
- 长内容：`@Lob` 只在企业仓 compliance-core 里，它已冻结，也不在主机里。别处的长文本都写 `columnDefinition = "TEXT"`。brix 的 3 处 `TEXT` 里，`TenantAuditLog.description` 是 2026-10-23 为了不让 `ddl-auto: update` 把列收窄成 `varchar(255)` 加的（brix `1f647ca4`），另两处写得更早；现在主机用的是 `validate`。
- 关联注解只有企业仓在用：`ManyToOne` 5 处、`OneToMany` 5 处、`OneToOne` 2 处、`JoinColumn` 12 处、`OrderBy` 5 处、`OrderColumn` 2 处。`ManyToMany`、`JoinTable`、`JoinColumns`、`MapsId`、`ForeignKey` 两仓都没人写。守卫按 D186 的清单放行（第 23 项 23h）。
- 缺省值：ArchUnit 把注解成员的缺省值也算成依赖，如 `@Query` 缺省的查询改写器、`@ManyToOne` 缺省的 `FetchType.EAGER`。守卫按"类自己写的"判定（23h，方案 §10.144），根没有写缺省值算不算。

### 1.2 证据（Hibernate 7.4.5，即主机里的版本）

不连库，看各写法在各方言上得到的列类型（`HbMap.java`）：

| 写法 | PostgreSQL | MySQL、MariaDB | Oracle | SQL Server | DB2 | H2 |
|---|---|---|---|---|---|---|
| `columnDefinition = "TEXT"` | TEXT | TEXT | TEXT | TEXT | TEXT | TEXT |
| String，`length = Integer.MAX_VALUE` | text | longtext | clob | varchar(max) | clob | clob |
| String，`@Lob` | oid | longtext | clob | varchar(max) | clob | clob |
| `byte[]`，`length = Integer.MAX_VALUE` | bytea | longblob | blob | varbinary(max) | blob | blob |
| `@JdbcTypeCode(SqlTypes.JSON)` | jsonb | json | blob | nvarchar(max) | clob | json |

`columnDefinition` 的原文在每种方言上都原样照抄：Oracle、DB2 没有 `TEXT` 类型，MySQL 的 `TEXT` 最多 64 KB，`jsonb` 只有 PostgreSQL 有。只写 `columnDefinition = "jsonb"` 的 String，DDL 是 `jsonb`，绑定却是 varchar。

再在一次性的 PostgreSQL 15 上验证（`HbValidate.java`）。`text` 列、`jsonb` 列各建一张表，每种写法先跑 `validate`，再写一条、读一条，最后用 JDBC 看库里存了什么：

| 列 | 写法 | validate | 写入、读回 | 库里存的 |
|---|---|---|---|---|
| text | `columnDefinition = "TEXT"` | 通过 | 一致 | 原文 |
| text | 什么都不写 | 通过 | 一致 | 原文 |
| text | `length = Integer.MAX_VALUE` | 通过 | 一致 | 原文 |
| text | `@Lob` | 不通过（期望 `oid`） | 读回一致 | 大对象的编号 `16399` |
| jsonb | `@JdbcTypeCode(SqlTypes.JSON)` | 通过 | 一致 | 原文 |
| jsonb | JSON 类型码加 `columnDefinition = "JSONB"` | 通过 | 一致 | 原文 |
| jsonb | 只写 `columnDefinition = "jsonb"` | 通过 | 写入失败 | — |
| jsonb | 什么都不写 | 不通过 | 写入失败 | — |

由此得出：

- `columnDefinition` 的原文原样进 DDL，换 DCP 就得改实体。在 `validate` 下，它还替换了 validate 要核对的类型名：只写 `jsonb` 的 String，不写原文时启动期就被 validate 拦下；写了原文反而通过，错要等到第一次写入才暴露。两仓没有这样写的存量。
- 有 JSON 类型码时，`columnDefinition = "JSONB"` 是多余的，PostgreSQL 方言本来就给 `jsonb`。
- 在平台参考 DCP 上，`length = Integer.MAX_VALUE` 和 `TEXT` 的读写结果相同；换别的库，由方言取长文本类型。它也能挡住 `ddl-auto: update` 把列收窄。它的值等于 Hibernate 的 `Length.LONG32`，写 `Integer.MAX_VALUE` 就不用引入 Hibernate 的类型。
- 在平台参考 DCP 上，`@Lob` 是大对象，与迁移建的 `text` 列不一致，validate 拦得住；不跑 validate 时，库里存的是大对象的编号，大对象还要另外清理。

### 1.3 要改的现文

根 3.4.0 的 `BRX-RS-DATA-024`：

| 位置 | 现文 |
|---|---|
| 第 1 项 | "……`LockModeType`，以及同一 Owner 实体之间的关联注解（`ManyToOne`、`OneToMany`、`OneToOne`、`JoinColumn` 等）。" |
| 第 3 项 | "……`Pageable`、`PageRequest`、`Sort`、`Page`、`Slice`、`Persistable` 和接口投影。……" |
| 第 4 项 | "Jakarta Persistence Criteria API，只能经 `Specification` 使用；" |
| 第 5 项 | "白名单的增删 MUST 经根级 RFC；具体工件坐标与版本由 BOM 锁定。" |
| 全条 | 没写注解属性里给数据库的原文、长内容怎么写、缺省值算不算 |

### 1.4 不改的现文

| 位置 | 为什么不改 |
|---|---|
| DATA-024 第 2 项 | JSON 照旧只写 `@JdbcTypeCode(SqlTypes.JSON)`，由方言映射；去掉多余的 `columnDefinition` 后行为不变（§1.2） |
| DATA-025 | 白名单之外的厂商注解本来就禁；本 RFC 只管白名单之内的注解怎么写 |
| DATA-031～DATA-036 | 迁移写 DDL、可移植 DDL 子集、`validate` 都不变。`TEXT` 在 v1 子集里；`JSONB`、`COMMENT ON` 仍要新增 DCP 验证。本 RFC 只是把映射里的原文挪回这些条款管的地方 |
| A-13、附录 A | 证明方式不变：白名单由 dependency/bytecode 扫描检查，新增的三项在同一条扫描里 |
| 四份专项 | 条文与本 RFC 无关；只改继承的根版本 |

---

## 2. 根蓝图的修订（写入 3.5.0）

`BRX-RS-DATA-024` 改为下文。第 2 项不变；原第 5 项顺延为第 8 项，文字不变：

> [BRX-RS-DATA-024] 插件 `plugin-core` MAY 编译依赖且只依赖以下持久化 API：
>
> 1. Jakarta Persistence 映射与回调：`Entity`、`Table`（含仅作元数据的 `Index`、`UniqueConstraint`）、`MappedSuperclass`、`Id`、`EmbeddedId`、`Column`、`Embeddable`、`Embedded`、`Enumerated`/`EnumType`、`Version`、`Convert`/`Converter`/`AttributeConverter`（转换器只能是纯 Java 逻辑）、`Transient`、生命周期回调（`PrePersist`、`PreUpdate`、`PreRemove`、`PostPersist`、`PostUpdate`、`PostRemove`、`PostLoad`）、`LockModeType`，以及同一 Owner 实体之间的关联注解：`ManyToOne`、`OneToMany`、`OneToOne`、`ManyToMany`、`JoinColumn`、`JoinTable`、`MapsId`、`OrderBy`、`OrderColumn`、`ForeignKey`，和它们属性里的 `FetchType`、`CascadeType`、`ConstraintMode`。可重复注解的容器（`Converts`、`JoinColumns`）随原注解。本项是闭合清单，没有列出的 Jakarta Persistence 注解（如 `Lob`、`ElementCollection`、`Inheritance`、`SecondaryTable`）不在白名单内。`GeneratedValue` 不在白名单内，主键 MUST 由应用侧经 `IdGeneratorCapability` 生成；
> 2. ORM 类型映射例外：只允许 `org.hibernate.annotations.JdbcTypeCode(SqlTypes.JSON)`，由 ORM 方言映射为各数据库的 JSON 类型；
> 3. Spring Data 声明式 Repository：`Repository`、`CrudRepository`、`ListCrudRepository`、`PagingAndSortingRepository`、`ListPagingAndSortingRepository`、`JpaRepository`、`JpaSpecificationExecutor` 接口；方法级 `@Query`（只允许 JPQL）、`@Modifying`、`@Lock`、`@Param`；`Pageable`、`PageRequest`、`Sort`（连同它的内部类型）、`Page`、`Slice`、`Persistable` 和接口投影。`@Modifying(clearAutomatically = true)` MUST 同时设置 `flushAutomatically = true`，防止清空持久化上下文时丢弃尚未刷盘的写入；
> 4. Jakarta Persistence Criteria API 与静态元模型，只能经 `Specification` 使用；
> 5. 映射只写可移植的元数据：白名单注解上 MUST NOT 出现写给数据库的原文，即 `columnDefinition`、`options`、`comment`、`check`（`CheckConstraint`），以及 `ForeignKey` 的 `foreignKeyDefinition`。列的数据库类型、注释、检查约束和外键定义 MUST 写在迁移里（DATA-031～DATA-034）。映射里的列类型由 ORM 按 Java 类型、`length`、`precision`、`scale` 和 DCP 决定的方言推出（DATA-021），`validate` 据此核对迁移建的列（DATA-035）；
> 6. 长内容用 `Column` 的 `length` 表达：有业务上限就写上限，没有就写 `Integer.MAX_VALUE`，由方言取该数据库的长文本或长二进制类型（平台参考 DCP 上是 `text`、`bytea`）。`Lob` 不在白名单内：在平台参考 DCP 上它映射为大对象，与迁移建的列不一致，大对象还要另外清理。成块的文件 SHOULD 经 `StorageCapability` 存放，实体只存引用；
> 7. 白名单按类自己写出来的注解和属性值判定：注解成员没有写出来的缺省值不算使用，如 `ManyToOne` 缺省的 `FetchType.EAGER`、`JoinColumn` 缺省的 `ForeignKey`、`Query` 缺省的查询改写器；
> 8. 白名单的增删 MUST 经根级 RFC；具体工件坐标与版本由 BOM 锁定。

同一版里根的其他改动：

- 文首的版本、日期、替代和变更类型改为 3.5.0；§12.2 首段补一句"v3.5.0 是对 v3.4.0 的 Minor 修订（实体映射只写可移植的元数据，RFC-016），`compatibilityEpoch` 保持 1"。
- §0.6、附录 A、附录 B 里的专项版本和引用改为同批发布的四份专项。这一步照 RFC-009 §3 的做法。
- `CHANGELOG-runtime-shell.md` 加 v3.5.0 一节。
- RFC-017、RFC-018 如果在 26f 之前获批，一起并入（D206）。其余正文沿用 3.4.0，发布清单在 26f 写定。

---

## 3. 施工（不等本 RFC 批准的部分）

| 点 | 内容 | 要等 3.5.0 吗 |
|---|---|---|
| 26a | 本 RFC 草案 | 不用 |
| 26b、26c | RFC-017（MANIFEST-006）、RFC-018（A-14）草案（D206），与本 RFC 互不依赖 | 不用 |
| 26d | brix 5 个类就地改：`JSONB` 删去 `columnDefinition`，`TEXT` 改成 `length = Integer.MAX_VALUE`（D208） | 不用 |
| 26e | 企业仓 13 个类就地改：`TEXT` 同上；`jsonb`/`JSONB` 6 处删去原文，它们都已有 JSON 类型码。与 26d 一起部署（D209） | 不用 |
| 26f～26h | 审批；根 3.5.0 和四份专项的候选稿；一批 ACTIVE（D205） | — |
| 26i | 守卫 `noPersistenceApiOutsideWhitelist` 检查第 5 项列出的属性（D207） | 要 |

26d、26e 只用 3.4.0 白名单里已有的写法（删去属性、改 `length`），迁移不动，所以在 3.4.0 下就合规。守卫按新条款收紧，要等 3.5.0 ACTIVE（方案 §2.1）。发布时两仓已经没有违反第 5、6 项的存量。冻结在 EX-2026-013 清单里的类照旧按类放行，不需要新的过渡期豁免。

---

## 4. 治理与版本

| 文档 | 下一版 | 类型 | 同一版里的改动 |
|---|---|---|---|
| 根 runtime-shell | 3.5.0 | Minor，`compatibilityEpoch` 保持 1 | 本 RFC §2；RFC-017、RFC-018 在 26f 之前获批的，一起并入（D206） |
| identity-auth | 1.1.1 | Patch | 只改继承的根版本 |
| frontend | 1.2.3 | Patch | 同上 |
| multi-tenant | 5.1.5 | Patch | 同上；`rebaseRequired=true` 不变 |
| super-admin | 5.0.1 | Patch | 同上；`rebaseRequired=true` 不变；RFC-014 仍随 super-admin 下一个有内容改动的版本审批 |

发布清单在 26f 写定（2026-12-06，D210）：RFC-017、RFC-018 都已获批，与本 RFC 一起并入根 3.5.0；候选稿每一处改动的依据见标准链路收尾方案 §10.165。

为什么是 Minor：根 §12.2 把"新增向后兼容 Capability/Manifest/红线"算作 Minor，把"破坏兼容"算作 Major。本 RFC 收窄了白名单内注解的写法，但：

1. 不改分层、生命周期、通信和数据所有权，A-13 的含义不变；
2. 两仓的存量在发布前改完（26d、26e），没有仓外的插件；迁移和数据库一行不改；
3. 有先例：RFC-001 把新增的约束算作 Minor（RFC-001 §10）。

为什么四份专项要各出一版：控制平面要求每个 ACTIVE 专项继承当前 ACTIVE 根的确切版本（校验器的 `validate_registry`），专项正文的文首也写着它继承的根版本。根 3.3.0 发布时，四份专项也各出了一个补丁版（identity-auth 1.0.1、frontend 1.2.1、super-admin 4.0.1、multi-tenant 5.1.3）。

按 §12 的做法登记：先写出候选稿，在 lock 中登记为不指导施工的 CANDIDATE；architecture-committee、security、SRE 批准后，登记哈希、commit 和批准记录，根 3.4.0 与四份专项的现行版本转为 SUPERSEDED。

---

## 5. 兼容性、迁移与回滚

- **兼容性**：插件作者能写的少了：映射里不能再写数据库原文，长文本不能再写 `TEXT`。数据库和迁移不变，平台参考 DCP 上的读写结果相同（§1.2）。
- **迁移**：无。
- **回滚**：26d、26e 的代码可以退回旧写法，旧写法在 3.4.0 下也合规。蓝图层面的回滚要新的 RFC（GOVERNANCE-009）。本 RFC 未批准时，根 3.4.0 保持 ACTIVE，守卫不收紧。

---

## 6. 审批

需要 architecture-committee、security、SRE 批准。批准范围是 §2 的根 3.5.0 修订和 §4 的版本类型。批准记录写入本文状态行和 lock。

| 角色 | 记录 | 批准时间 |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-06:rfc-016:architecture-committee` | `2026-12-06T15:01:10+09:00` |
| security | `user-authorization:2026-12-06:rfc-016:security` | `2026-12-06T15:01:10+09:00` |
| sre | `user-authorization:2026-12-06:rfc-016:sre` | `2026-12-06T15:01:10+09:00` |

批准人：`jsq`。负责人 2026-12-06 答"三份都收"（标准链路收尾方案 §10.165，D210）。
