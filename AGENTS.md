# Brix Architecture Context

These instructions apply to every analysis, design, documentation, and code task in this repository.

## Mandatory preflight

Before analyzing or changing files:

1. Read `docs/architecture-baselines.lock.yaml` as JSON. It is the machine-readable architecture status registry.
2. Run `python3 scripts/validate_architecture_baseline.py --require-active --check-instructions` from the repository root.
3. Select the single `ROOT` blueprint whose status is `ACTIVE` and read that document.
4. Select and read every task-relevant `SPECIALIZED` blueprint whose status is `ACTIVE`.
5. State the selected root and specialized versions before presenting conclusions or editing files. Use the declaration: `已读取并校验当前仓库架构基线`.

Do not rely on chat history, summaries, cached context, or internal memory as architecture authority. Never claim that `AI 内部记忆已更新`; only report that the current repository baseline was read and validated.

## Authority and stop rules

- Only `ACTIVE` records may guide new code.
- `CANDIDATE`, `SUPERSEDED`, and `ARCHIVED` records are review or historical evidence and must not guide implementation.
- A document under `docs/archived/` must never guide implementation, including a registered candidate.
- Authority order is the active root blueprint, then an applicable active specialized blueprint, then implementation plans and code evidence.
- A specialized blueprint may narrow its domain but must not override its declared root inheritance.
- `rebaseRequired=true` does not revoke an explicitly `ACTIVE` architecture record, but it blocks claims of `Implementation Accepted` or `GA` and must be disclosed.
- On any missing file, validation failure, hash mismatch, ambiguous task domain, version conflict, inheritance conflict, or SSoT conflict: `停止施工`, stop before editing, and report the conflict. Do not choose a convenient version.

## Domain selection

- Frontend shells, web/mobile UI, BrixUI, routing, and design tokens require the active `frontend` blueprint.
- Platform administrator identity, bootstrap, login, permissions, or `/api/platform/**` work requires the active `super-admin` blueprint.
- Tenant identity, isolation, tenant data, context selection, tenant token, tenant authorization (roles, permissions, grants, data scopes), or `app-tenant` work requires the active `multi-tenant` blueprint.
- Authentication, login, credentials, MFA, sessions, hosted login pages, BFF, or identity-provider work requires the active `identity-auth` blueprint; platform administrator or tenant login work also reads `super-admin` or `multi-tenant`.
- Cross-domain work must read every affected active specialized blueprint and apply the strictest compatible rule.

## Frozen blueprint governance

Never silently modify an active frozen blueprint. An architecture change requires a new versioned document, a new hash-locked registry record, an explicit state transition for the old record, and the required review evidence. Plans, prompts, source comments, tests, and AI responses cannot override the registry.

When a version retires, the same change moves its blueprint into `docs/archived/` under the same file name, sets `path` in its record, updates `docs/README.md` and `docs/archived/README.md`, and states the new version's locked SHA-256 in its changelog. The validator fails if a retired blueprint is outside `docs/archived/`, if `docs/README.md` disagrees with the lock or links a retired document, if `docs/archived/README.md` does not list every file in its folder, or if an ACTIVE blueprint has no such changelog entry. `.gitattributes` keeps Git from converting the line endings of locked files under any `core.autocrlf`, and the validator fails if a registered blueprint loses that protection.

## 开发规则：点、线、面与插线板

负责人 2026-12-07 定。原话："先以点再连线从线连成面"；"这个不就是插线板而业务插件是接在接线板的电器"。

- **点、线、面。** 点是一个插件或功能，即电器。线是消息标准链路，即命令、事件、查询和端点，也就是插线板。面是多租户和平台（身份、租户、超管），每个点都在面上运行。
- **一个点做完，再做下一个。** 做完是指代码、测试、文档和合并都完成；一次性回归和部署按批做，见下面的"开发方法"。做完的点只经契约对外：它的命令、事件、查询和端点的 Schema 已发布并锁定。这就是留给下一个点接的接口。
- **单向门只认插孔规格。** 插孔规格是插件和调用方照着写的东西，以后一改，已经接上的插件或调用方就得跟着改。它包括：契约（Schema、插件清单的写法）；向插件作者和调用方承诺的语义（投递、顺序、幂等、截止时间、失败时答什么）；线上格式和数据结构。门禁只有在保护插孔的承诺时才算插孔规格。例如插件只能经平台的持久化能力写库，事件才能和业务在同一个事务里提交。
- **插线板自身的安全是双向门。** 认证、限流、大小上限、告警、吞吐和故障恢复以后都能改，插件不用动。这类问题进加固清单或待办，并写明什么时候做；严重的先修，见"开发方法"。
- **电器内部，挂到用得上它的那个点上。** 管插件内部写法的门禁（线程、反射、Spring 容器、平台内部库等）在主线写第一个业务插件之前做完。故意绕过守卫的通道（按名字调代码等）等到第一个第三方插件仓库接入时再做。
- **范围。** 现阶段的单向门队列只收消息标准链路和多租户上的插孔规格。别的线（身份认证、前端 UI 壳）的插孔规格记进那条线，开工做那条线时先做。
- **新发现先看严不严重，严重的先修（见"开发方法"）。不严重的只问一句：以后改它，已经接上的插件或调用方要不要跟着改？**
  - 要改，而且在消息标准链路或多租户上：排到单向门队列最后。
  - 要改，但在别的线上：记进那条线。
  - 不用改：进待办，写明什么时候做；负责人也可以把它挑进加固清单。
  - 调查中顺带发现的绕过守卫的新路径，不进单向门队列。

当前的单向门队列、加固清单、待办和各项的去处，都在 `docs/v3.3.0-运行壳-标准链路收尾-设计方案.md` §11.1。

## 设计规则：达到大厂标准即可

负责人 2026-12-26 定。原话："未来的设计不需要过度设计达到大厂设计标准即可，讲清楚代价和解决代价的方法即可，如果有大厂的成熟代码可以复用是最好的"；删除兼容代码、只留一个标准插件，"目的就是为了减少评审时间和评审链路的长度"。

- **先找现成的。** 次序是：直接用成熟的库；用不了，照一家大厂的做法写；都没有，才自己设计。不用现成的，写一句为什么，请负责人同意。引进库以前核对许可证、是否还在维护、和 ACTIVE 蓝图有没有冲突。
- **选定一家，照着做。** 不把几家的做法拼在一起，不为少见的情形加规则。想多加一条，先问负责人。
- **讲清楚代价。** 每个代价写三样：什么时候发生，后果是什么，怎么解决（告警、人工处理，或者到什么条件再补）。写清楚就可以定稿，不要求代价为零。丢数据或改错数据、越权、跨租户、没登录就能用，不能当作代价接受。
- **链路越短越好。** 标准消息链路用 `app-tenant` 验收。没有使用者的写法、兼容代码和扩展点不加；已经有的，删掉。
- **用到了再加。** 负责人 2027-01-02 补充，原话："用到哪些点的时候再加上保证代码是纯净可演化的，这样也能避免一些没有必要的校验"。
  - 包、接口、配置项和校验，做到第一个真的用它的那个点再加；加就在那个点里做完整，代码、测试、文档都有。
  - 换了新做法，旧的在同一批里删掉。
  - 还不存在的用法，不为它写校验、守卫规则和测试；记进待办，写明做到哪个点时加。
  - 不能省的有三样：ACTIVE 蓝图要求的检查；今天就碰得到的严重问题；插孔规格，接第一个使用者时就要定对。
- **评审有上限。** 设计评审最多两轮，见 `docs/v1.0-独立架构评审标准.md` §6。

## 开发方法：点、批、周

负责人 2026-12-17 定。目的：质量不降，开发加快，尽快看到成果。原话："改完一个整体的功能或者列表再做"（指一次性回归和部署）；"独立架构评审的强度我觉得不要降低，这个是代码的最后一道屏障"。

- **每个点。**
  - 先写能复现问题的测试或脚本，在旧代码上看它失败；改完再看它通过。
  - 推一个分支跑 CI，没有新的失败再合并。等 CI 的时候跑企业仓 verify、写记录。
  - 记录不超过 20 行：改了什么、守住它的测试、提交号、没做的事。
- **高风险的点多一道。** 高风险指：事务和加锁、消息投递、登录和权限、租户隔离、会改数据的迁移。等 CI 的时候，请一个独立评审者按评审标准 §4.3 和 §10 读这次的改动。严重的发现改完再合并。
- **不再做反证。** 不再把修好的代码改坏、看测试会不会失败：第一步已经看过它失败。蓝图要求的负例、并发、故障注入和重复消费测试，守卫规则的违规样例，照旧要写。
- **每批一次。** 一批就是一个完整的功能，或者一整张清单，中途不收尾。全部的点合并以后：跑一次一次性回归，部署一次，在共享环境验一次，然后告诉负责人：这批改了什么，在哪里能看到。开工前把清单定好；估计一周做不完的先切成几张，每张都能单独用。
- **独立架构评审什么时候做，由负责人决定。** 负责人 2026-12-27 定。原话："现在每周一次太频繁了，改为我来决定什么时候评审"。负责人说了才开，会话不自己开，也不按日期补；到了里程碑（评审标准 §2），先提醒负责人。按 `docs/v1.0-独立架构评审标准.md` 做，单独开一个会话，手上的清单不用停。高风险的点合并前的那一道照旧。
- **严重问题先修。** 严重指：丢数据或改错数据；越权、跨租户、没登录就能用；主机、订阅或流程卡死；正常并发下大量请求失败。当天记下，做完手上的点就修，不看它是哪种门。只有负责人能推迟。

每一步的细节在 `docs/v3.3.0-运行壳-标准链路收尾-设计方案.md` §11。
