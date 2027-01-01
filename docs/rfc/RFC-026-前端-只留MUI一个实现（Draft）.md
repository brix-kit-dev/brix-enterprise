# RFC-026：组件库只留 MUI 一个实现（Draft）

> **文档类型**：RFC（frontend Minor 修订的提案；超管专项同批改一条链接，不修订根蓝图和其他专项）
> **状态**：已批准（2027-01-02，architecture-committee、security、SRE，决定记录 `user-authorization:2027-01-02:rfc-026`），条款并入前端 v1.3.0，2027-01-02 生效。本文是决策背景，**不指导施工**，施工依据是 ACTIVE 蓝图
> **起草日期**：2027-01-02
> **依据基线**：runtime-shell 3.8.0（ACTIVE 根蓝图）；frontend 1.2.7、identity-auth 1.2.1（ACTIVE）；super-admin 5.2.1、multi-tenant 6.1.0（ACTIVE，`rebaseRequired=true`）
> **来源**：负责人 2027-01-01："我决定使用MUI……native可以删除"；[代码整理：实施计划](../v1.2.7-前端架构-代码整理-实施计划.md) 第 10 点
> **拟修订**：frontend 的 §1、§2、§3.1、§3.4、§3.5、§4、§7、附录 D。下一版 1.3.0，Minor，兼容代际 1 不变

本文沿用根蓝图的 RFC 2119 关键词约定。

---

## 0. 结论

1. 页面用的组件（按钮、表格、对话框）只由 MUI 一个实现提供。自己写的那一套（`infra-adapter-ui-native`）从蓝图去掉，代码随后删除。
2. "可以换组件库"这件事不变，改由测试来保证：任何实现都要通过同一套契约测试，才能交给控制台用。这一条写成新规矩 `BRX-FE-UI-006`。
3. 全局图里的 `infra-adapter-router-web`、`infra-adapter-state-web`、`infra-adapter-mf-web` 没有人在用，也从图上去掉。

---

## 1. 为什么现在改

- **两套实现要做两遍。** 换成 MUI 以前，契约测试在 native 上查出 55 处没做到，在 MUI 上 65 处。MUI 的已经补完；native 再补一遍，没有人用。
- **MUI 已经能用了。** 登录页和两个控制台改用它的代码做好了，在真的浏览器里走过，电脑和手机宽度都看过。发布这一版时（2027-01-02）这些代码还在分支上，没有进主干，也没有部署，主干上用的仍是 native；等多租户清单一部署核对完再合并。
- **换得了换不了，以前没有证据。** 蓝图说换适配器时页面零改动，证据一栏写的是"待验证"。现在有一套测试说得清楚，不必靠养着第二套实现来证明。
- **图上画着没有的东西。** 那三个适配器没有任何模块依赖，照图施工的人会去用它们。

---

## 2. 修订（写入 1.3.0）

| 位置 | 改成 | 意思 |
|---|---|---|
| §1 全局图，Layer 2C | 删两行：<del>`infra-adapter-ui-native` ── 实现 UIAdapter + NativeDesignTokenResolver</del>、<del>`infra-adapter-router-web` / `infra-adapter-state-web` / `infra-adapter-mf-web`</del>；加一行 <ins>`infra-adapter-http-web` ── 实现 HttpCapability</ins> | 图上只画在用的 |
| §2 表，S2 | `infra-adapter-ui-<del>{mui,native}</del><ins>mui</ins>/` | |
| §3.1 BrixUI 方框里的图 | <ins>`infra-adapter-ui-mui` ← 唯一实现（@mui/material）；换成别的库：新写一个适配器，先通过契约测试，再提 RFC 和架构评审</ins>；删 <del>`infra-adapter-ui-native` ← 零依赖轻量实现</del>、<del>`infra-adapter-ui-antd` ← 可选扩展（需 RFC + 架构评审）</del> | 以后还能换，只是不再养着备用的 |
| §3.1，方框之后 | <ins>[BRX-FE-UI-006] `UIAdapter` 的每一个实现 MUST 通过同一套契约测试（`platform-devtools/ui-adapter-contract-tests`），没做到的 MUST NOT 列为例外后交给控制台使用；这套测试 MUST 是合并前的必过检查。</ins> | 能不能换，由测试说了算 |
| §3.4 的图和表 | `uiAdapter = <del>muiAdapter \| nativeAdapter</del><ins>muiUIAdapter</ins>`；两处 `infra-adapter-ui-<del>{mui,native}</del><ins>mui</ins>` | |
| §3.4 末句 | 切换适配器<del>（`muiAdapter` ↔ `nativeAdapter`）</del>时，Shell 层布局组件**零改动**。 | |
| §3.5 表 | 删 <del>`NativeDesignTokenResolver`</del> 一行 | |
| §4 Layer 2 | `infra-adapter-ui-<del>{mui,native}</del><ins>mui</ins>` → DesignTokenResolver 实现 | |
| §7 表，UIAdapter 一行 | 改造项：UIAdapter 契约和 <del>MUI/Native Adapter</del><ins>适配器</ins>；证据：<del>contract suite + adapter substitution test</del><ins>contract suite（BRX-FE-UI-006）+ 真的浏览器里走过主要流程，电脑和手机宽度</ins> | |
| 附录 D，Q6 | 换 <del>Native 适配器时 `NativeSidebar`</del><ins>别的适配器时，那一边的 Sidebar</ins> 必须做一模一样的布局逻辑 | |

文首版本改为 1.3.0；§9 照发布惯例登记。超管专项附录里有一条链接按文件名指到前端蓝图，同批只改这条链接，发 5.2.2（Patch）。

---

## 3. 看过、不用改的

| 位置 | 为什么不改 |
|---|---|
| FE-1～FE-13 | 不变。插件照旧不能直接用 MUI（FE-4） |
| 附录 B、C 的 Ant Design 参考列 | 只是对照，帮着判断一个属性是不是各家都有 |
| §3.1 的组件清单 | 清单里的 `Container`、`Message` 契约里没有，数目也对不上。这是契约本身的事，和第三批的接口一起核对、一起改 |
| 根蓝图 §9 | 只说有 UIAdapter，不说由谁实现 |
| 手机 App | 不在这份里。负责人定：先换好 MUI，再谈 |

---

## 4. 影响、兼容和退回

- **影响谁**：自己装配主机、选了 native 的人要改用 `infra-adapter-ui-mui`。仓库里的登录页和两个控制台在同一批里换掉，合并以后就没有这样的主机了。只用 `useUI()` 的插件不用改。
- **兼容**：契约（`UIAdapter`）一个字不变，不收紧也不放宽红线，只加一条证据规矩，所以是 Minor。
- **退回**：native 的代码留在 Git 历史里；控制台换回去只改装配的一行和依赖。

---

## 5. 代价

| 代价 | 说明 |
|---|---|
| 页面变大 | 登录页的脚本从 114 KB 变成 253 KB（压缩后），控制台从 261 KB 变成 417 KB。第一次打开多下载一次，以后走浏览器缓存 |
| 跟着 MUI 升级 | 大版本会改写法，这次从 7 到 9 改了十几处，都在适配器里，页面没有动。契约测试会指出哪里坏了 |
| 只有一个实现时，契约容易长成它的样子 | 契约由 `contract-layer-purity` 守着，不许出现 MUI 的类型；新加属性照 §3.1 的"最小公共集" |

---

## 6. 没有选的

| 方案 | 为什么不选 |
|---|---|
| 留着 native 当备用 | 没有人用的代码很快会坏，出事时也顶不上 |
| 去掉 UIAdapter，页面直接用 MUI | 以后重新设计界面，要改每一个页面；负责人要的是组件可以换 |
| 只删代码，不改蓝图 | 蓝图和代码对不上，照蓝图施工的人会去找不存在的包 |

---

## 7. 审批

需要 architecture-committee、security、SRE 批准。批准范围：§2 的各行，§4 的分级。

| 角色 | 记录 | 批准时间 |
|---|---|---|
| architecture-committee | `user-authorization:2027-01-02:rfc-026` | 2027-01-02T08:49:27+09:00 |
| security | `user-authorization:2027-01-02:rfc-026` | 2027-01-02T08:49:27+09:00 |
| sre | `user-authorization:2027-01-02:rfc-026` | 2027-01-02T08:49:27+09:00 |
