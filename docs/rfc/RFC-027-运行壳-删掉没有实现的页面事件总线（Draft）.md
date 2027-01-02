# RFC-027：删掉没有实现的页面事件总线（Draft）

> **文档类型**：RFC（根蓝图 Minor 修订的提案；专项只跟着改继承的根版本）
> **状态**：已批准（2027-01-03，architecture-committee、security、SRE，决定记录 `user-authorization:2027-01-03:rfc-027`），批准的是企业仓 `aa8a070` 里的文字。条款随下一次根版本并入，不单独发一版；新版生效以前，蓝图、代码和 lint 提示都不动。本文是决策背景，**不指导施工**，施工依据是 ACTIVE 蓝图
> **起草日期**：2027-01-02
> **依据基线**：runtime-shell 3.8.0（ACTIVE 根蓝图）；frontend 1.3.0、identity-auth 1.2.1、super-admin 5.2.2、multi-tenant 6.1.0（ACTIVE）
> **来源**：[代码整理：实施计划](../v1.2.7-前端架构-代码整理-实施计划.md) 第三批。负责人 2027-01-02："都按建议　删前端事件总线、旧登录类型、两个转手入口，留状态库入口；改蓝图的 RFC 先给你批"
> **拟修订**：根 `BRX-RS-UI-005` 一条，随下一次根版本发布（Minor，`compatibilityEpoch` 保持 1）

本文沿用根蓝图的 RFC 2119 关键词约定。

---

## 0. 结论

1. 根蓝图有一条写到了前端的 `useEventBus()`。它是给同一个网页里的插件互相发通知用的，现在只剩约定，没有实现，也没有人用。请把它的名字从这一条里去掉，代码随后删除。
2. 这一条真正要守的规矩不变：网页里的交互不能代替后端的事件和命令。
3. **后端的 Kafka 总线完全不受影响。** 两样东西名字像，是两回事（第 1 节的表）。
4. 前端这条总线有 3 个名字在 npm 上发布过，删它们还要一条豁免。那是另一个问题，写在 [RFC-028](RFC-028-前端-提前删掉npm上发布过的名字（Draft）.md)，分开答。

---

## 1. 两条"总线"不是一回事

| | 前端的 `useEventBus()` | 后端的 `EventBusCapability`（Java） |
|---|---|---|
| 在哪里 | 一个浏览器标签页里 | 服务器上，经发件表和 Kafka |
| 关掉页面 | 就没了 | 不受影响，消息不丢 |
| 现在 | 没有实现，一调用就报错 | 每天在用 |
| 这次 | **删** | **一个字不改** |

前端也有一个叫 `EventBusCapability` 的类型，和 Java 的同名，要删的只是前端这一个。

---

## 2. 改哪一条

只改根蓝图 §9.2 的一条。<ins>下划线</ins>是新加的，<del>删除线</del>是去掉的。

| | 文字 |
|---|---|
| 改前 | [BRX-RS-UI-005] `useEventBus()` 只用于 UI 进程内交互，MUST NOT 替代后端 Integration Event/Command。 |
| 改后 | [BRX-RS-UI-005] <del>`useEventBus()` 只用于</del> UI 进程内<ins>的</ins>交互<del>，</del> MUST NOT 替代后端 Integration Event/Command。 |

意思：网页里怎么互动都行，但不能拿它代替后端的事件和命令，这一句和原来一样，只是不再提一样没有实现的东西的名字。不新立规矩：以后用到时再加，照根蓝图 §12.2 表里"新增向后兼容 Capability"那一行办。

其余照发布惯例改：文首、§12.2 首段、GOVERNANCE-019、§0.6、附录 A 和附录 B 的版本，`CHANGELOG-runtime-shell.md`；GOVERNANCE-031 之后加一条裁决记录：

> | 议题 | 唯一裁决 | 规范入口 |
> |---|---|---|
> | 网页里的交互 | 不得代替后端的事件和命令；现在没有页面里的事件总线，用到时再加 | UI-005 |

什么时候发布：放进**下一次根版本**，不为它单独发一次。等着进下一版的还有收尾方案待办"下次发根版本时"一行的几句。

---

## 3. 为什么删，不是补一个实现

- **没有人用。** 两个仓库的页面、控制台和脚手架模板都没有调用它。主机也没有登记它，写了就报错。原来有过一份实现（`platform-eventbus-web`），没有页面接上它，第二批当作没人引用的包删了。
- **留着会误导。** 蓝图、lint 提示和网站都叫人去用一样不能用的东西。
- **现在用不着。** 一个插件的页面想知道别的插件改了什么，向后端再查一次就有，而且是准的。页面里的通知只在一个标签页里有效，别的窗口、别的人都收不到。
- **以后要加不难。** 旧的一份还在 Git 历史里。等真有插件用得上，再照那时的需要设计（负责人 2027-01-02："用到哪些点的时候再加上"）。
- **删的原因是没人用，不是这种做法不对。** 真要加时由主机提供一条，别人也是这样做的：[Grafana 把页面里的总线交给插件](https://grafana.com/developers/plugin-tools/how-to-guides/panel-plugins/subscribe-events)，
  [AWS 的微前端指南](https://docs.aws.amazon.com/prescriptive-guidance/latest/micro-frontends-aws/cross-interactivity.html)让外壳管一条、各个微前端共用。

没有选的：

| 方案 | 为什么不选 |
|---|---|
| 留着不动，说明里写"没有实现" | 蓝图里照旧有它的名字，写插件的人照旧会去找 |
| 现在就做一个 | 没有用它的人，不知道该做成什么样 |
| 只删代码，不改蓝图 | 蓝图和代码对不上 |

---

## 4. 新版根蓝图发布以后，一起改的地方

前提有两个：新版根蓝图已经生效；RFC-028 的豁免（EX-2026-025，2027-01-02 批准，2027-02-28 到期）那时还有效，过期了就另外请批。

brix 仓库：

| 哪里 | 改什么 |
|---|---|
| `runtime-sdk-react` | 删 `src/hooks/useEventBus.ts`；`src/hooks/index.ts`、`src/index.ts` 里的导出（`useEventBus`、`UseEventBusResult`、`EventBusCapability`、`EventHandler`）；README 两处 |
| `runtime-sdk-api-web` | `src/types/event.ts` 里删 `EventBusCapability`、`EventBusCapabilityType`、`EventHandler`，`Unsubscribe` 留下（登录、多语言、导航、主题都在用）；导出清单的测试和快照；README 一处 |
| `runtime-orchestrator-web` | `PluginManager.ts`：有总线才发的那段 `emitEvent` 和 11 处调用，它们今天什么也不做；`WebUIRuntime.ts` 的 `eventBus` 取值；`GovernanceEnforcer.ts` 一句注释。运行时自己的事件（`runtime:ready` 等）不经这条总线，不动 |
| `eslint-config-architecture` | **规则一条不放松**：Kafka、AMQP 的客户端，`events`、`node:events`、`eventemitter3`、`mitt`、`tiny-emitter` 照旧不许用。只改 5 条提示的文字、文件头一句和 README 一行，不再叫人去用它，改成：事件在插件的后端发布；页面要知道变化，经 Repository 再查一次 |
| 网站 5 页 | `api/overview.md` 两行（第 61、62 行）、`api/typescript/runtime-sdk-api.md` 两节、`concepts/runtime-shell.md` 两处（第 60 行的例子、第 138 行的后半句）、`concepts/plugin-model.md` 前端的例子、`guides/frontend-development.md` 的 "Event Handling" 一节。最后这一节说页面能用它收到后端的事件，这从来不是真的 |
| `website/docs/migration/changelog.md` | 写明删了什么，要做什么 |

企业仓：`docs-dev/Capability命名对称表.md` 里 `EventBusCapability` 一行改成"只有后端有"。

**不碰**：Java 的 `io.runtime.sdk.capability.EventBusCapability`、插件清单、发件表、Kafka，和网站上讲后端的页面。

做完的标志和这一批别的点一样：相关包的测试、类型检查和 lint 通过，登录页不变，控制台只少被删的名字，CI 全绿再合并。

---

## 5. 分级、代价和退回

- **为什么是 Minor**：规矩一条不放宽，兼容代际不变。根 §4.1 的能力目录里没有前端这条总线，后端的一行不动。前端 1.3.0 去掉没有人用的适配器时也是 Minor。
- **代价**：蓝图多一次文字改动。写前端插件的人少一个名字可用，而它本来就不能用。
- **退回**：代码在 Git 历史里；蓝图要加回来，也照 §12.2 办。

---

## 6. 审批

需要 architecture-committee、security、SRE 批准第 2 节的文字和第 4 节的清单。批准以后，随下一次根版本发布，再照第 4 节删代码。

不批的话：蓝图不改，代码照旧留着，只在说明里写明它没有实现。

| 角色 | 记录 | 批准时间 |
|---|---|---|
| architecture-committee | `user-authorization:2027-01-03:rfc-027` | 2027-01-03T00:21:12+09:00 |
| security | `user-authorization:2027-01-03:rfc-027` | 2027-01-03T00:21:12+09:00 |
| sre | `user-authorization:2027-01-03:rfc-027` | 2027-01-03T00:21:12+09:00 |

负责人 2027-01-03 答的原话："批准 RFC"。问的时候写明了：改前改后的文字；随下一次根蓝图发布一起改，不单独发一版；新版生效以后才删代码；后端的 Kafka 总线一个字不改；不批就留着。
