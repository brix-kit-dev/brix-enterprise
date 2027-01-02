# Capability 命名对称表 — Java / TypeScript 交叉参考

> **版本**: v1.0  
> **日期**: 2025-07  
> **关联**: 架构评审 M2 (Java/TS Capability 命名不对称), Blueprint NM3  
> **规范**: Java 端与 TypeScript 端能力接口名称应一一对应

---

## 1. 命名不对称清单（需修正）

没有。最后一项是前端的 `PluginStateCapability`：没有实现，也没人用，2027-01-02 删掉了，不用再改名。

---

## 2. 已对齐的能力（无需修改）

| Java 端 | TypeScript 端 | 状态 |
|---------|--------------|------|
| `EventBusCapability` | `EventBusCapability` | ✅ 对齐 |
| `AuthCapability` | `AuthCapability` | ✅ 对齐 |

---

## 3. 平台专属能力（无跨端对应，无需对齐）

### 3.1 Java 后端专属

| 能力名称 | 说明 | 无 TS 对应原因 |
|----------|------|---------------|
| `FileStorageCapability` | 文件存储（OSS/本地） | 后端 I/O |
| `IdGeneratorCapability` | 分布式 ID 生成 | 后端雪花算法 |
| `LockCapability` | 分布式锁 | 后端并发控制 |
| `StateStoreCapability` | 按键存的状态，同一主机的几个实例共用 | 页面的状态放在 React 里，要留下来的经接口存到后端 |
| `ObservabilityCapability` | 可观测性（metrics/tracing） | 后端 APM |

### 3.2 TypeScript 前端专属

| 能力名称 | 说明 | 无 Java 对应原因 |
|----------|------|----------------|
| `I18nCapability` | 国际化 | 前端 UI 文案翻译 |
| `NavigationCapability` | 路由导航 | 前端 SPA 路由 |
| `ThemeCapability` | 主题/设计令牌 | 前端 CSS 变量 |
| `GovernedEventBusCapability` | 治理增强事件总线 | 前端事件治理扩展 |
| `TenantCapability` | 当前租户和切换租户 | 后端由 Runtime 解析租户，插件从调用上下文取 |
| `HttpCapability` | 页面的 Repository 调本主机的 API | 后端调外部服务用 `ExternalHttpCapability`，服务写在清单里 |

---

## 4. 命名规范（NM3 对齐规则）

1. **同一概念使用相同名称** — 跨 Java/TS 的能力接口名必须完全一致
2. **后缀统一**: 均使用 `Capability` 后缀（不使用 `Service`/`Provider`/`Manager`）
3. **Config 后缀**: `{CapabilityName}Config`（如 `AuthCapabilityConfig`）
4. **平台专属能力允许不对称** — 仅限后端/前端特有基础设施能力
5. **修改优先级**: 先改消费者少的一端（通常是 Java 端改动影响范围更小）
