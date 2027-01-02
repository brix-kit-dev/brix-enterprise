# RFC-028：前端，提前删掉 npm 上发布过的名字（Draft）

> **文档类型**：RFC（请批一条临时豁免；不改任何蓝图）
> **状态**：已批准（2027-01-02，决定记录 `user-authorization:2027-01-02:ex-2026-025`），豁免 EX-2026-025 已登记，2027-02-28 到期。本文是决策背景，**不指导施工**
> **起草日期**：2027-01-02
> **依据基线**：runtime-shell 3.8.0（ACTIVE 根蓝图）的 CAP-019、CAP-022、CAP-023
> **来源**：[代码整理：实施计划](../v1.2.7-前端架构-代码整理-实施计划.md) 第二批第 5、6 点，第三批第 2～6 点和第 12 点
> **决定**：登记豁免 EX-2026-025（第 4 节是全文），只管名单上的 255 个名字

---

## 0. 结论

1. 根蓝图的规矩：发布过的公开名字，要先标弃用，至少留六个月和两个小版本，到下一个大版本才删。
2. 代码整理删掉的名字里，有 **250 个**在 npm 上发布过，已经合并进主干。删的时候漏了和 npm 对照，没有先请负责人批。这是漏做的一步，不是已经批过的。
3. 还有 5 个也在 npm 上，没有删，等这次的答复。
4. 推荐批准：查到的事实说明，没有发现谁在用它们（第 2 节）。不批也有路走，代价在第 5 节。

---

## 1. 是哪些名字

2027-01-02 把 npm 上还挂着的 6 个包逐个下载，用 TypeScript 编译器读出公开的名字，和主干逐个对照，再沿着 Git 历史找到删它的提交。名单由脚本生成，全部列在附录 A。

| 包（npm 上都只有 1.0.0，2026-03-18 发布） | 删掉的名字 | 哪几个提交 | 起草时 |
|---|---|---|---|
| `platform-shared`、`platform-config-web`、`platform-router-web`、`platform-state-web` | 152 个，整包 | `26a40cfa` | 已合并 |
| `platform-navigation-web` | 31 个，包还在 | `2a02eb71` | 已合并 |
| `runtime-sdk-api-web` | 67 个，包还在 | `0ab2dd2c`、`36893789`、`abfc062a`、`1addd52a`、`ad03fdeb` | 已合并 |
| `runtime-sdk-api-web` | `LoginResult` 的两个字段 `requireMfa`、`mfaSession` | 第三批第 13 点 | **没有删** |
| `runtime-sdk-api-web` | 前端的 `EventBusCapability`、`EventBusCapabilityType`、`EventHandler` | 第三批第 14 点，另外要等 [RFC-027](RFC-027-运行壳-删掉没有实现的页面事件总线（Draft）.md) | **没有删** |

四个整包的删除，负责人 2027-01-02 答过，原话："都按建议 四个包和三份说明都删，npm 标弃用，命令由你登录后运行"。那次批的是删包和在 npm 上标弃用，问的时候没有提到这条规矩，也没有登记豁免，所以一起写进来。

负责人 2026-12-19 关于"现在就删"的决定（D286、EX-2026-022）说的是没有发布过的公开 Java 类型，**不包括这里的前端名字**。这是新的一条。

不在这条里的：

- 2026 年 5 月的两个旧提交还去掉过 3 个名字（`ConfigCapability`、`MUI_THEME_TOKENS`、`MUI_DARK_THEME_TOKENS`）和几个字段。那时还没有这条规矩（2026-07-27 才进根蓝图）。
- `runtime-sdk-react`、`shared-runtime-web`、`runtime-orchestrator-web`、`platform-auth-web` 等 17 个包，1.0.0 在 2026-03-16 发布当天就撤下了，npm 上没有能装的版本。

对照的范围是名字和字段；同一个名字底下写法的变化没有对照。

---

## 2. 会影响谁

- **已经装了 1.0.0 的人：不受影响。** 那一版一直在 npm 上，不会变，也不撤下来。
- **以后升级的人**：用了这些名字，要改代码。
- **五个包照说明书就装不上。** `platform-shared`、`platform-config-web`、`platform-state-web`、`platform-navigation-web` 的依赖写着只在本仓库里有效的 `workspace:*`；`platform-router-web` 要求的 `shared-runtime-web` 在 npm 上没有。能正常装的只有 `runtime-sdk-api-web`。真的试装过的是 `platform-shared`（报错），其余四个是照依赖说明判断的。
- **装得上的那个，TypeScript 找不到它的类型。** `runtime-sdk-api-web` 的 `package.json` 把类型入口写成 `./dist/types/index.d.ts`，包里没有这个文件（`dist` 里只有 `index.js`）。
  拿编译器试过：严格模式下一引用就报错（TS7016），不开严格模式，引用进来的都没有类型。删掉的 67 个名字里，55 个是纯类型，从包的入口本来就取不到；另外 12 个运行时有值，写 JavaScript 的人取得到。
- **别的包的入口也是坏的。** `platform-navigation-web`、`platform-router-web`、`platform-state-web`、`platform-config-web` 用 `import` 时都指向 `dist/index.mjs`，包里没有这个文件。
- **下载量看不出有人在用。** 从发布到年底，六个包各被下载 250～289 次；装不上的五个和装得上的那个差不多，说明多半是镜像和扫描程序。但这不能证明一个人也没有。
- 两个仓库里没有代码用它们：每一点删之前都查过，删之后类型检查、测试和 CI 都通过。

---

## 3. 为什么推荐批准

- `runtime-sdk-api-web` 里的那些能力，主机都没有接上，照着写一调用就报错。有几个以前有过实现，在没人引用的包里，第二批一起删了。其余是辅助的类型和没有人用的工具。
- 仓库里这几个包已经是 3.2.0，以后再往 npm 发布，本来就跨了大版本。缺的是"先标弃用、留够时间"这一步。
- 先加回来再等 4.0.0，写第一个业务插件的人会看到一批不能用的名字。

---

## 4. 豁免全文

照这份登记进 `architecture-exemptions.json`，写法同已经关闭的 EX-2026-024。

| 项 | 内容 |
|---|---|
| id | EX-2026-025 |
| title | 代码整理删掉 npm 上 1.0.0 发布过的前端名字，不经弃用期，也不等 4.0.0 |
| ruleIds | BRX-RS-CAP-019、BRX-RS-CAP-022、BRX-RS-CAP-023 |
| artifacts | 只有 RFC-028 附录 A 的 250 个名字（补登记，已经合并），和还没有删的 5 个：`requireMfa`、`mfaSession`、`EventBusCapability`、`EventBusCapabilityType`、`EventHandler`（前端的，不是 Java 的） |
| owner | runtime-sdk-api-web / platform-navigation-web |
| reason | 没有代码用它们，其中的能力主机都没有接上；npm 上的 6 个包有 5 个照自己的依赖说明装不上，剩下的一个没有带类型文件，也没有发现使用者。四个整包的删除和 npm 上标弃用，负责人 2027-01-02 批准过 |
| risk | 很小，但不能证明没有人在用。照正常的装法、从包的入口取得到的，只有 `runtime-sdk-api-web` 里 13 个运行时的值（12 个已经删，还有 `EventBusCapabilityType`）；有人在 JavaScript 里用了它们，或者绕过入口自己改了配置，升级后要改代码 |
| compensatingControls | npm 上的 1.0.0 不撤；更新日志写明删了什么、换成什么；下一次往 npm 发布时用比 1.0.0 高的大版本，说明里附上这份名单；名单以外、npm 上有的名字，照 CAP-022、CAP-023 |
| expiresOn | 2027-02-28 |
| exitCriteria | 5 个没有删的都删掉并合并；事件总线的 3 个到期时还在等根蓝图，就移出本条，另外请批。此后本豁免移除 |

---

## 5. 不批的话

把已经合并的 250 个名字照原样加回来，标上弃用，留到 4.0.0；那 5 个也留着，标弃用。代价：

- 最多加回约 1.5 万行（含测试和说明），其中四个整包占 9 千多行；
- 四个包在 npm 上已经标了弃用，仓库里还得继续编译、测试它们；
- 主机没有接上的能力照旧摆在公开的接口里，说明里要逐个写明不能用。

好处是完全照规矩走，从 1.0.0 升级上来的人有一段过渡时间。

---

## 6. 以后怎么不再漏

删公开的名字以前，先和 npm 上挂着的版本逐个对一遍；npm 上有的，先标弃用，或者先请负责人批一条豁免，再删。这是做法，写进了实施计划，不为它加检查程序。

---

## 7. 审批

| 记录 | 批准时间 |
|---|---|
| `user-authorization:2027-01-02:ex-2026-025` | 2027-01-02T23:52:24+09:00 |

负责人 2027-01-02 答的原话："批准豁免"。问的时候写明了：250 个已经合并，5 个还没有删；删那四个包时没有说明有这条规矩；风险很小，但不能证明没有人在用；2027-02-28 到期；不批就把名字加回来、标弃用。

---

## 附录 A：已经合并的 250 个名字

| 提交 | 包 | 个数 | 名字 |
|---|---|---|---|
| `0ab2dd2c`（第三批第 2 点） | `runtime-sdk-api-web` | 13 | `ModuleLifecycleEvent`、`ModuleMetadata`、`ModuleState`、`PageConfig`、`PluginDependency`、`PluginInstance`、`PluginLoader`、`PluginLoaderCapability`、`PluginLoaderCapabilityType`、`PluginLoadError`、`PluginManifest`、`PluginMetadata`、`RemoteComponentProps` |
| `36893789`（第三批第 3 点） | `runtime-sdk-api-web` | 7 | `LayoutCapability`、`LayoutCapabilityType`、`LayoutChangeEvent`、`LayoutChangeHandler`、`LayoutMode`、`LayoutRequestResult`、`LayoutState` |
| `abfc062a`（第三批第 4 点） | `runtime-sdk-api-web` | 13 | `ConfigCapabilityType`、`ConfigStoreCapability`、`ConfigStoreCapabilityType`、`PluginStateCapability`、`PluginStateCapabilityType`、`PluginStateChangeEvent`、`PluginStateSubscribeOptions`、`PluginStoreState`、`StateChangeEvent`、`StateChangeListener`、`StatePersistenceOptions`、`StateStoreCapability`、`StateStoreCapabilityType` |
| `1addd52a`（第三批第 5 点） | `runtime-sdk-api-web` | 19 | `BackpressureConfig`、`BackpressureError`、`BackpressureMetrics`、`BackpressureOverflowStrategy`、`BaseEvent`、`EventMessage`、`EventMetadata`、`EventPriority`、`EventPublishOptions`、`EventSubscriptionOptions`、`GovernedEvent`、`GovernedEventBusCapability`、`GovernedEventBusCapabilityType`、`GovernedEventHandler`、`GovernedEventMetadata`、`MetadataEvent`、`SubscriptionOptions`、`WebEventEmitOptions`、`WebEventSubscribeOptions` |
| `ad03fdeb`（第三批第 6 点） | `runtime-sdk-api-web` | 15 | `ApiError`、`ApiResponse`、`AuthInfo`、`BaseUser`、`CapabilityMetadata`、`DeepReadonly`、`NavigationOptions`、`Optional`、`PagedRequest`、`PagedResponse`、`RequiredFields`、`RouteChangeListener`、`RouterCapability`、`RouterCapabilityType`、`SimpleCapabilityProvider` |
| `2a02eb71`（第二批第 6 点） | `platform-navigation-web` | 31 | `AggregatedManifest`、`AggregatedMenu`、`AggregatedRoute`、`BreadcrumbItem`、`createManifestAggregator`、`createMenuRegistry`、`DependencyConfig`、`DevServerConfig`、`DynamicMenuContextValue`、`DynamicMenuProvider`、`DynamicMenuProviderProps`、`FederationConfig`、`HostPluginConfig`、`ManifestAggregator`、`ManifestAggregatorConfig`、`MenuDeclaration`、`MenuFilter`、`MenuRegistry`、`MenuRegistryConfig`、`PageConfig`、`PageDeclaration`、`PageParam`、`PermissionChecker`、`PermissionDeclaration`、`PluginInfo`、`PluginRuntimeConfig`、`SharedDependency`、`UIPluginManifest`、`useDynamicMenu`、`useMenuData`、`useRouteData` |
| `26a40cfa`（第二批第 5 点） | `platform-shared` | 114 | `assert`、`assertNotNull`、`AsyncResult`、`AUTH_ERROR_CODES`、`BaseEvent`、`CacheOptions`、`calculateBackoffDelay`、`camelCase`、`cancelableDelay`、`CAPABILITY_PREFIX`、`capitalize`、`checkPasswordStrength`、`COMMON_ERROR_CODES`、`createDailySequenceIdGenerator`、`createIdGenerator`、`createRetryable`、`createSequenceIdGenerator`、`debounce`、`deepClone`、`deepMerge`、`DEFAULT_CACHE_OPTIONS`、`DEFAULT_RETRY_COUNT`、`DEFAULT_RETRY_DELAY`、`DEFAULT_RETRY_OPTIONS`、`DEFAULT_TIMEOUT`、`delay`、`delayWith`、`ERROR_CODES`、`EventMetadata`、`EventPriority`、`EventPublishOptions`、`EventSubscriptionOptions`、`extractTimestampFromId`、`formatCurrency`、`formatDate`、`formatDuration`、`formatFileSize`、`formatNumber`、`formatPercent`、`formatRelativeTime`、`generateCacheKey`、`generateNanoId`、`generateShortId`、`generateSnowflakeId`、`generateTimestampId`、`generateUUID`、`HTTP_METHODS`、`HTTP_STATUS`、`httpDelay`、`HttpError`、`HttpErrorCode`、`HttpErrorCodeType`、`HttpMethod`、`IdGeneratorConfig`、`IdStrategy`、`InterceptorManager`、`isArray`、`isBoolean`、`isEmpty`、`isFunction`、`isInRange`、`isInteger`、`isNotNullOrUndefined`、`isNullOrUndefined`、`isNumber`、`isNumeric`、`isObject`、`isPositive`、`isPromise`、`isString`、`isValidBankCard`、`isValidEmail`、`isValidIdCard`、`isValidIPv4`、`isValidJSON`、`isValidPhone`、`isValidUnifiedCreditCode`、`isValidUrl`、`isValidUUID`、`kebabCase`、`LogLevel`、`MAX_EVENT_HISTORY`、`MetadataEvent`、`NAVIGATION_ERROR_CODES`、`nextTick`、`PaginatedResult`、`PaginationParams`、`parseFileSize`、`PasswordStrength`、`PasswordStrengthResult`、`PLATFORM_VERSION`、`PlatformConfig`、`PlatformError`、`PlatformType`、`PLUGIN_ERROR_CODES`、`PluginMetadata`、`RequestConfig`、`requestIdleCallback`、`RequestInterceptor`、`ResponseInterceptor`、`RETRYABLE_NETWORK_ERRORS`、`RETRYABLE_STATUS_CODES`、`RetryOptions`、`RuntimeEnvironment`、`shouldRetry`、`SimpleCache`、`SimpleSnowflake`、`STORAGE_KEY_PREFIX`、`STORAGE_KEYS`、`throttle`、`truncate`、`withCache`、`withRetry`、`withTimeout` |
| `26a40cfa`（第二批第 5 点） | `platform-config-web` | 6 | `ConfigCapabilityImpl`、`ConfigFetchError`、`ConfigHttpClient`、`ConfigStore`、`createConfigCapability`、`createConfigCapabilitySync` |
| `26a40cfa`（第二批第 5 点） | `platform-router-web` | 23 | `AggregatedRoute`、`AuthGuardRoute`、`AuthGuardRouteProps`、`clearComponentCache`、`CombinedGuardRoute`、`CombinedGuardRouteProps`、`createRouteElements`、`DynamicRouteRenderer`、`DynamicRouteRendererProps`、`HistoryEntry`、`HistoryService`、`ModuleLoader`、`NavigateOptions`、`NavigationInterceptor`、`PermissionChecker`、`PermissionGuardRoute`、`PermissionGuardRouteProps`、`ReactRouterAdapter`、`RouterInjector`、`RouterInjectorProps`、`RouterService`、`Unsubscribe`、`UrlChangeListener` |
| `26a40cfa`（第二批第 5 点） | `platform-state-web` | 9 | `GlobalState`、`NamespaceInfo`、`NamespaceManager`、`PersistenceConfig`、`PluginStateCapabilityConfig`、`PluginStateCapabilityImpl`、`StateChangeListener`、`StateStore`、`Unsubscribe` |

按包数：同一个名字在两个包里公开过的，算两个。`platform-shared` 的名单包括它的子入口；`IdGeneratorConfig`、`IdStrategy`、`createIdGenerator` 只在子入口 `id` 里。
