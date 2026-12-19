# Brix Enterprise Solutions

业务插件放在这里，一个 `app-*` 目录一个插件。插件只依赖运行壳的契约 `io.brix:runtime-sdk-api`，不碰 Kafka、Redis、HTTP 客户端这些基础设施，也不碰别的插件的代码和表。

## 插件

| 插件 | 做什么 | 现状 |
|---|---|---|
| `app-tenant` | 租户的企业扩展；标准消息链路的测试插件 | 还是旧写法，正按当前契约重写，没有装进主机 |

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

能照着抄的例子是 brix 的 `packages/@brix/samples`：`sample-orders` 和 `sample-shipping` 两个插件，把接口、事件、命令、查询、任务都用到了，`sample-e2e` 在真的主机、PostgreSQL 和 Kafka 上跑它们。

一个插件三个 Maven 模块：

```text
app-xxx/
├── xxx-api/      契约：Schema 和由它生成的类型，别的插件只许依赖这一个
├── xxx-core/     业务逻辑、实体和仓库接口
└── xxx-server/   插件入口（BrixPlugin）、处理器、
                  META-INF/brix/plugin-manifest.yaml、数据库迁移
```

## 构建

```bash
# 编译所有模块
mvn clean install

# 编译单个模块
mvn clean install -pl app-tenant -am

# 跳过测试
mvn clean install -DskipTests
```

## 架构验证

每个插件模块都有一个 ArchUnit 测试，只导入本模块的类，跑本模块 moduleKind 的守卫档案：

```java
@AnalyzeClasses(locations = ModuleClasses.class)
class ArchitectureTest {

    @ArchTest
    static final ArchTests PROFILE = BrixArchitectureRules.pluginProfile();
}
```

api 模块跑 `pluginApiProfile()`，core 跑 `pluginProfile()` 或 `coreProfileV2()`，server 跑 `pluginProfile()`。模块的 kind 只看元数据，不看名字：插件的 `src/main/resources/META-INF/brix/plugin-manifest.yaml` 在 `modules[]` 里写每个模块的坐标和 moduleKind。没有这份清单的插件，门禁直接不通过。

api 模块的 pom 和它的父 pom（profiles 里的也算）在 test 范围之外只许依赖 `io.brix:runtime-sdk-api`：api 声明的依赖会传给每个用它编译的插件，框架依赖放进 core 或 server，或者改成 test 范围。门禁接上之前旧 api 模块已有的依赖，按模块冻结在各自的 `src/test/resources/META-INF/brix/guard/api-non-contract-dependencies.txt` 里（豁免 EX-2026-014）：一行一个 `<groupId>:<artifactId> <scope>`，可选依赖在后面加 `optional`。清单只减不增：清单之外的依赖让门禁失败，范围或 optional 改了也算新的依赖；pom 删掉一个依赖，清单里那一行要一起删，不删门禁也失败。api 和 core 模块的 `src/main/resources` 里不放 ServiceLoader 登记（`META-INF/services`）和 Spring 自动配置（`META-INF/spring.factories`、`META-INF/spring/`），插件的 provider 只由 server 模块发布。

每次推送，Architecture Baseline 都用 `scripts/check_guard_profiles.py` 核对：插件根下有主代码的模块都有 kind，每个模块都有上面那样的测试，测试没有 `@Disabled`、`@ArchIgnore`，也不调别的 kind 的档案；api 模块的依赖和 api、core 模块的登记文件也按上一段核对。仓库里每个模块（主机的也算）声明测试包（`<type>test-jar</type>` 或 `<classifier>tests</classifier>`）都要自己写上 `<scope>test</scope>`，`<dependencies>`、`<dependencyManagement>` 和 profiles 里的都一样：测试包里是测试代码，比如 runtime-orchestrator 的进程内传输，只给自动化测试当替身，不能进任何模块的 jar，更不能进主机（标准链路收尾方案 D250、D253）。

```bash
# 运行架构测试
mvn test -Dtest=ArchitectureTest

# 在仓库根目录核对档案、api 的依赖、登记文件和测试包的范围（要 PyYAML：pip install -r scripts/requirements-architecture.txt）
python3 scripts/check_guard_profiles.py
```

## 许可证

商业许可证 - Brix Enterprise
