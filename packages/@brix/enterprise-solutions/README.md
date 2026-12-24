# Brix Enterprise Solutions

业务插件放在这里，一个 `app-*` 目录一个插件。插件只依赖运行壳的契约 `io.brix:runtime-sdk-api`，不碰 Kafka、Redis、HTTP 客户端这些基础设施，也不碰别的插件的代码和表。

## 插件

| 插件 | 做什么 | 现状 |
|---|---|---|
| `app-tenant` | 租户的企业扩展，现在是每个租户一份机构资料（联系人和介绍）；也是标准消息链路的测试插件 | 按当前契约写，装在独立主机里 |

2026-12-19 退役了 11 个旧业务插件：booking、carousel、case、compliance、contracts、identity、intake、messenger、partners、products、storage。它们按更早的模型写成，大多绕过运行壳的端点、事件和持久化。代码留在 git 历史里，最后一个带着它们的提交是 `5bf5073`；它们建过的数据库表和数据没有动。以后要哪块业务，按当前契约新写，不从旧代码搬。

## 怎样写一个插件

契约以[运行壳架构设计蓝图](../../../docs/README.md)为准，写法看 brix 仓库的指南（`website/docs/guides/`）：

| 想做什么 | 看哪份 |
|---|---|
| 从头建一个插件，清单怎么写 | `plugin-development.md` |
| 提供 HTTP 接口 | `endpoints.md` |
| 发事件、订阅事件，收发命令 | `events-and-commands.md` |
| 给别的插件查，或查别的插件 | `queries.md` |
| 定时任务 | `tasks.md` |
| 测试和架构守卫 | `testing.md`、`architecture-guard.md` |

能照着抄的例子有两处：

- `app-tenant`：跟平台租户打交道的写法。订阅平台的事件，向 `platform-tenant` 查询成员，自己的表和迁移，接口，自己发的事件。`tenant-e2e` 在运行壳、PostgreSQL 和 Kafka 上把它和 `platform-tenant` 一起跑。
- brix 的 `packages/@brix/samples`：`sample-orders` 和 `sample-shipping` 两个插件，把接口、事件、命令、查询、任务都用到了，`sample-e2e` 在真的主机、PostgreSQL 和 Kafka 上跑它们。

一个插件三个 Maven 模块：

```text
app-xxx/
├── xxx-api/      契约：Schema 和由它生成的类型，别的插件只许依赖这一个
├── xxx-core/     业务逻辑、实体和仓库接口
└── xxx-server/   插件入口（BrixPlugin）、处理器、
                  META-INF/brix/plugin-manifest.yaml、数据库迁移
```

要在真的数据库和 Kafka 上测，就再加一个只放测试的 `xxx-e2e`，照 `tenant-e2e` 写，它不产出构件。

## 构建

```bash
# 编译所有模块
mvn clean install

# 编译单个插件
mvn clean install -pl app-tenant -amd

# 跳过测试
mvn clean install -DskipTests
```

`tenant-e2e` 要一个空的 PostgreSQL，地址和账号放在环境变量 `BRIX_P0_POSTGRES_URL`、`BRIX_P0_POSTGRES_USER`、`BRIX_P0_POSTGRES_PASSWORD` 里，不设就跳过。每次运行建一个自己的 schema，跑完删掉；Kafka 由测试自己在进程里起。要用 `verify` 或 `install` 跑，`test` 不行：运行时按 jar 认插件的构件。

## 架构验证

每个插件模块都有一个 ArchUnit 测试，只导入本模块的类，跑本模块 moduleKind 的守卫档案：

```java
@AnalyzeClasses(locations = ModuleClasses.class)
class ArchitectureTest {

    @ArchTest
    static final ArchTests PROFILE = BrixArchitectureRules.pluginProfile();
}
```

api 模块跑 `pluginApiProfile()`，core 和 server 跑 `pluginProfile()`。模块的 kind 只看元数据，不看名字：插件的 `src/main/resources/META-INF/brix/plugin-manifest.yaml` 在 `modules[]` 里写每个模块的坐标和 moduleKind。没有这份清单的插件，门禁直接不通过。

api 模块的 pom 和它的父 pom（profiles 里的也算）在 test 范围之外只许依赖 `io.brix:runtime-sdk-api`：api 声明的依赖会传给每个用它编译的插件，框架依赖放进 core 或 server，或者改成 test 范围。api 和 core 模块的 `src/main/resources` 里不放 ServiceLoader 登记（`META-INF/services`）和 Spring 自动配置（`META-INF/spring.factories`、`META-INF/spring/`），插件的 provider 只由 server 模块发布。server 模块也不登记 Spring 自动配置，类里不用 `@AutoConfiguration`、`@Bean` 这些装配类型：插件由运行时按清单和 `BrixPlugin` 装配，登记了守卫档案就不通过。

每次推送，Architecture Baseline 都用 `scripts/check_guard_profiles.py` 核对：插件根下有主代码的模块都有 kind，每个模块都有上面那样的测试，测试没有 `@Disabled`、`@ArchIgnore`，也不调别的 kind 的档案；api 模块的依赖和 api、core 模块的登记文件也按上一段核对。仓库里每个模块（主机的也算）声明测试包（`<type>test-jar</type>` 或 `<classifier>tests</classifier>`）都要自己写上 `<scope>test</scope>`，`<dependencies>`、`<dependencyManagement>` 和 profiles 里的都一样：测试包里是测试代码，比如 runtime-orchestrator 的进程内传输，只给自动化测试当替身，不能进任何模块的 jar，更不能进主机（标准链路收尾方案 D250、D253）。

```bash
# 运行架构测试
mvn test -Dtest=ArchitectureTest

# 在仓库根目录核对档案、api 的依赖、登记文件和测试包的范围（要 PyYAML：pip install -r scripts/requirements-architecture.txt）
python3 scripts/check_guard_profiles.py
```

## 许可证

商业许可证 - Brix Enterprise
