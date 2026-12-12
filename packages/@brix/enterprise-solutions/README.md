# Brix Enterprise Solutions

> **版本**: 3.0.0  
> **日期**: 2026-01-27

---

## 架构定位

**Layer 1: 插件能力层（Plugin Layer）**

本仓库包含所有业务插件模块，每个插件仅依赖 runtime-sdk-api 能力契约。

```text
Layer 3: Host 层（组装层）        ← 加载本层插件
    ↓
Layer 2.5: 能力实现层            ← 本层不依赖
    ↓
Layer 2: 能力契约层              ← 仅依赖此层
    ↑
Layer 1: 插件能力层 ★ 本仓库 ★    ← 业务实现
```

### 架构红线

| 规则 | 说明 |
|------|------|
| ❌ 禁止依赖 infra-adapters | 不直接依赖适配器层 |
| ❌ 禁止依赖 Kafka/Redis 等 | 不直接依赖基础设施 |
| ❌ 禁止依赖其他插件内部类 | 插件间通过事件通信 |
| ✅ 仅依赖 runtime-sdk-api | 能力契约接口 |
| ✅ 可依赖 JPA/标准持久化 | spring-boot-starter-data-jpa |

---

## 概述

Brix Enterprise Solutions 是基于 Runtime Shell 架构的商业业务模块集合。所有模块仅依赖 `runtime-sdk-api` 能力契约，不直接依赖任何基础设施（Kafka/Redis/等）。

## 模块列表

| 模块 | 说明 | 优先级 | 状态 |
|------|------|:------:|:----:|
| app-booking | 预约管理 | P0 | ✅ 已迁移 |
| app-identity | 用户身份 | P1 | ✅ 已迁移 |
| app-messenger | 消息通知 | P1 | ✅ 已迁移 |
| app-carousel | 轮播组件 | P2 | ✅ 已迁移 |
| app-partners | 合作方目录 | P2 | ✅ 已迁移 |
| app-products | 产品目录 | P2 | ✅ 已迁移 |
| app-storage | 存储服务 | P3 | ✅ 已迁移 |
| app-contracts | 合同管理 | P3 | ✅ 已迁移 |

## 架构原则

### 依赖约束

```text
┌─────────────────────────────────────────────────────────────┐
│  ✅ 允许依赖                                                │
│  ─────────────────────────────────────────────────────────  │
│  • io.brix:runtime-sdk-api (能力契约)                       │
│  • org.springframework.boot:spring-boot-starter-data-jpa    │
│  • jakarta.persistence:jakarta.persistence-api              │
│  • 业务无关的工具类 (Lombok, MapStruct, Jackson)            │
├─────────────────────────────────────────────────────────────┤
│  ❌ 禁止依赖                                                │
│  ─────────────────────────────────────────────────────────  │
│  • org.springframework.kafka:spring-kafka                   │
│  • org.springframework.data:spring-data-redis               │
│  • io.brix:infra-adapter-* (基础设施适配器)                 │
│  • io.brix:host-* (Host 实现)                               │
│  • 任何其他 app-* 模块的内部类                       │
└─────────────────────────────────────────────────────────────┘
```

### 模块结构

每个业务模块遵循统一的目录结构：

```text
app-xxx/
├── pom.xml                     # 模块 POM
├── module-manifest.yaml        # 模块声明文件
├── xxx-api/                    # API 层
│   └── src/main/java/
│       └── io/brix/enterprise/app/xxx/api/
│           ├── dto/            # 数据传输对象
│           ├── event/          # 事件定义
│           └── request/        # 请求对象
├── xxx-core/                   # 核心层
│   └── src/main/java/
│       └── io/brix/enterprise/app/xxx/
│           ├── controller/     # REST 控制器
│           ├── service/        # 业务服务
│           ├── domain/         # 领域模型
│           │   ├── entity/     # 实体
│           │   └── repository/ # 仓储接口
│           └── handler/        # 事件处理器
└── xxx-ui/                     # UI 层（可选）
    ├── ui-manifest.yaml
    └── src/
```

## 开发环境

### 快速启动

使用统一开发脚本启动任意模块：

**Windows (PowerShell)**:
```powershell
# 启动 identity 模块（包含 Docker 基础设施）
.\scripts\start-dev.ps1 -Module identity

# 启动 products 模块（跳过 Docker，假设已运行）
.\scripts\start-dev.ps1 -Module products -SkipDocker

# 启动 contracts 后端（跳过前端，强制重新构建）
.\scripts\start-dev.ps1 -Module contracts -SkipFrontend -Rebuild
```

**Linux/Mac**:
```bash
# 启动 identity 模块
./scripts/start-dev.sh identity

# 启动 products 模块（跳过 Docker）
./scripts/start-dev.sh products --skip-docker

# 启动 contracts 后端（强制重新构建）
./scripts/start-dev.sh contracts --skip-frontend --rebuild
```

### 开发基础设施

开发环境提供以下服务：

| 服务 | 端口 | 说明 |
|------|------|------|
| PostgreSQL | 5432 | 数据库 (brix/brix123) |
| Redis | 6379 | 缓存/会话 |
| Adminer | 8092 | 数据库管理 UI |
| MailHog | 8025 | 邮件测试服务 |

单独启动基础设施：
```bash
docker compose -f scripts/docker-compose-dev.yml up -d
```

---

## 构建

```bash
# 编译所有模块
mvn clean install

# 编译单个模块
mvn clean install -pl app-booking -am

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

api 模块跑 `pluginApiProfile()`，core 跑 `pluginProfile()` 或 `coreProfileV2()`，server 跑 `pluginProfile()`。模块的 kind 只看元数据，不看名字：插件的 `src/main/resources/META-INF/brix/plugin-manifest.yaml` 在 `modules[]` 里写每个模块的坐标和 moduleKind；还没有这份清单的 10 个旧插件，它们的 30 个模块由仓库根目录的 `scripts/guard-profiles-legacy.txt` 给出（豁免 EX-2026-015，只减不增，新模块写进 `plugin-manifest.yaml`，不进这份清单）。

api 模块的 pom 和它的父 pom（profiles 里的也算）在 test 范围之外只许依赖 `io.brix:runtime-sdk-api`：api 声明的依赖会传给每个用它编译的插件，框架依赖放进 core 或 server，或者改成 test 范围。门禁接上之前旧 api 模块已有的依赖，按模块冻结在各自的 `src/test/resources/META-INF/brix/guard/api-non-contract-dependencies.txt` 里（豁免 EX-2026-014）：一行一个 `<groupId>:<artifactId> <scope>`，可选依赖在后面加 `optional`。清单只减不增：清单之外的依赖让门禁失败，范围或 optional 改了也算新的依赖；pom 删掉一个依赖，清单里那一行要一起删，不删门禁也失败。api 和 core 模块的 `src/main/resources` 里不放 ServiceLoader 登记（`META-INF/services`）和 Spring 自动配置（`META-INF/spring.factories`、`META-INF/spring/`），插件的 provider 只由 server 模块发布。

每次推送，Architecture Baseline 都用 `scripts/check_guard_profiles.py` 核对：插件根下有主代码的模块都有 kind，每个模块都有上面那样的测试，测试没有 `@Disabled`、`@ArchIgnore`，也不调别的 kind 的档案；api 模块的依赖和 api、core 模块的登记文件也按上一段核对。仓库里每个模块（主机的也算）声明测试包（`<type>test-jar</type>` 或 `<classifier>tests</classifier>`）都要自己写上 `<scope>test</scope>`，`<dependencies>`、`<dependencyManagement>` 和 profiles 里的都一样：测试包里是测试代码，比如 runtime-orchestrator 的进程内传输，只给自动化测试当替身，不能进任何模块的 jar，更不能进主机（标准链路收尾方案 D250、D253）。

```bash
# 运行架构测试
mvn test -Dtest=ArchitectureTest

# 在仓库根目录核对档案、api 的依赖、登记文件和测试包的范围（要 PyYAML：pip install -r scripts/requirements-architecture.txt）
python3 scripts/check_guard_profiles.py
```

## 迁移指南

从旧 `plugins/plugin-xxx` 迁移到新架构的施工方案，见[文档入口](../../../docs/README.md)的“在用的施工方案”。

## 许可证

商业许可证 - Brix Enterprise
