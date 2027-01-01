# RFC-025：租户里的第二个人怎样进来（Draft）

> **文档类型**：RFC（multi-tenant Minor 修订的提案；不修订根蓝图和其他专项）
> **状态**：已批准（2027-01-01，architecture-committee、security、SRE，决定记录 `user-authorization:2027-01-01:rfc-025`），条款并入多租户 v6.1.0，2027-01-01 生效。本文是决策背景，**不指导施工**，施工依据是 ACTIVE 蓝图
> **起草日期**：2027-01-01
> **依据基线**：runtime-shell 3.8.0（ACTIVE 根蓝图）；multi-tenant 6.0.0、super-admin 5.2.1（ACTIVE，`rebaseRequired=true`）；identity-auth 1.2.1、frontend 1.2.7（ACTIVE）
> **来源**：[多租户剩下的部分：实施计划](../v6.0.0-多租户功能最小实现-实施计划.md) 第 2 节、3.1 第 1 点；负责人 2027-01-01 同意三张清单，也同意员工一侧的再确认提前做（D429）
> **拟修订**：multi-tenant 的 §0.4、§5.5、§5.7、§6.4、§9.8.2、§11.3、`BRX-TENANT-ENTRY-005`、§19。下一版 6.1.0，Minor，兼容代际 4 不变；根、identity-auth、super-admin、frontend 不改

本文沿用根蓝图的 RFC 2119 关键词约定。"后续成员"指首位所有者以后进来的每一位同事，包括后来任命的所有者。

---

## 0. 结论

1. 后续成员也靠邀请进来，和首位所有者**共用一套**：同一张表、同一个接受入口、同一种补发。怎样处理，服务端只看邀请记录上的用途。
2. 跨租户访问登记表里现有的两行放宽到两种邀请。不加新行；凭什么找、能碰哪些表，都不变。
3. 在租户里改人、改权限、改安全设置，都要先再确认一次是本人。这一版写明是哪些操作。
4. 去掉邀请表里一列没有用的东西。

---

## 1. 为什么现在改

- **没有登记就不能做。** §6.4 规定：表外的跨租户访问一律禁止。打开邀请链接的人还不在租户里，系统要凭链接里的令牌去找是哪个租户的哪张邀请，这就是一次跨租户访问。今天登记的只有首位所有者的邀请。
- **接受的步骤只写了一半。** §5.7 第 3、5 条说后续成员用同一套邀请、服务端按用途分派，后面的流程却只写了首位所有者的。
- **哪些操作要先再确认，租户一侧没有清单。** 身份认证 `BRX-IA-MFA-004` 要求"租户内的成员权限变更、数据导出、安全策略变更"先再确认。平台一侧有清单（super-admin `BRX-SA-AUTH-007`），租户一侧没有；邀请一位管理员算不算，各人会有各人的读法。

---

## 2. 修订（写入 6.1.0）

| 位置 | 改成 | 意思 |
|---|---|---|
| §6.4 表第 2 行，登记项 | <del>FIRST_OWNER 邀请解析</del><ins>邀请解析（`FIRST_OWNER` 与 `TENANT_MEMBER`）</ins> `first-owner-invitation-resolution` | 凭链接里的令牌，两种邀请都找得到。一次最多一张；找到以后，只能进这张邀请所属的租户 |
| 同一行，审计 | 接受事务内的租户目录审计<del>与 Outbox</del><ins>；首位所有者的另写 Outbox</ins>（§5.7、§10.1） | 后续成员进来不发事件，今天没有谁要用 |
| §6.4 表第 3 行，可访问的租户表 | `sys_tenant_invitation`（<del>仅 `FIRST_OWNER`、`PENDING`</del><ins>两种用途，仅 `PENDING`</ins>）；…… | 受邀的人设好账号以后，把等着这个邮箱的邀请都寄出去 |
| §6.4 表下，新加第 5 点 | <ins>5. 第 2、3 行的登记项名和审计动作名里的 first-owner，是先有首位所有者的邀请时起的。v6.1.0 起两种邀请共用，名字不改；访问键和可访问的租户表不变。</ins> | 动作名写进了发布过的审计 Schema 和数据库约束，改名要多做一份 Schema 和迁移，没有用处 |
| §11.7 `BRX-TENANT-ENTRY-005` | <del>FIRST_OWNER 接受入口必须由 Manifest 声明</del><ins>接受邀请的入口由 `FIRST_OWNER` 与 `TENANT_MEMBER` 共用，按 §5.7 第 5 条分派，必须由 Manifest 声明</ins>，……调用方不得提交或覆盖 tenant authority、purpose、inviter type、platform operator ref、<ins>inviter member id、</ins>target role 或<del> owner member id</del><ins> member id</ins>。 | 只有一个入口。调用方说自己是什么用途、什么角色，都不算数，只认邀请记录 |
| §5.7 第 3 条末尾 | ……成员邀请不改变租户状态和租户数量配额。<ins>受邀人接受时，在同一事务里创建 `ACTIVE` 的 Member（角色取自邀请）和 Profile，并写租户审计；租户不是 `ACTIVE` / `TRIAL` 就拒绝。</ins> | 停用了的租户进不去人 |
| §5.7 首位 `OWNER` 接管流程之后 | 新加"后续成员接受邀请的流程（伪代码）"，全文见表下 | |
| §5.5 建表语句 | <del>`token_verifier_version VARCHAR(32) NOT NULL,           -- 算法/参数版本标识，支持升级`</del> | 这一列是为以后换哈希算法准备的。邀请只活几天，换算法时旧的重发就行；数据库里从来没有建过它 |
| §9.8.2 "对象关系约束"一段之后 | <ins>除 `tenant:profile:read`、`tenant:member:read`、`tenant:audit:read` 以外，用上表权限码的 Endpoint 都是身份认证专项 `BRX-IA-MFA-004` 所说的租户内敏感操作，MUST 按根 `BRX-RS-SECURITY-015` 声明再验证（v6.1.0）。</ins> | 看，不用；改，都要。邀请、重发、撤销，改角色，停用、恢复，任命所有者，重置双因素，改安全设置，都算。标准照身份认证 §12：密码加动态码，15 分钟以内确认过的不再问 |
| §11.3 模块表，接受一行 | <del>FIRST_OWNER 接受</del><ins>接受邀请（`FIRST_OWNER` 与 `TENANT_MEMBER`）</ins> | |
| 同一张表，新加一行 | <ins>成员与邀请</ins>；Page <ins>`TenantMemberPage`</ins>；Hook <ins>`useTenantMembers`、`useMemberInvitations`</ins>；Repository <ins>`TenantMemberRepository`、`MemberInvitationRepository` → HttpCapability</ins>；Guard <ins>Actor Guard + `tenant:member:read`；操作按 §9.8.2 的权限码显隐；不显示 token/URL</ins> | 员工控制台的成员页 |
| §0.4 实施验收项 | <ins>- [ ] I12 — 后续成员经邀请加入（§5.7）：共用的接受入口按邀请记录的用途分派；用过、过期、撤销和别人的邀请都被拒；并发接受只创建一个 Member；不改变租户状态和配额</ins> | |
| §19 证据表 | "FIRST_OWNER/配额"改为 <ins>FIRST_OWNER、成员邀请/配额</ins>，条款加 <ins>§6.4、ENTRY-005</ins>；"员工 MFA"一行的条款加 <ins>§9.8.2</ins> | 每条规矩都对得上一种证据 |

§5.7 新加的流程：

```sql
-- 后续成员接受邀请
BEGIN;
SELECT * FROM sys_tenant_invitation
  WHERE token_hash = :tokenHash
  FOR UPDATE;
-- 校验 purpose=TENANT_MEMBER、status=PENDING、expires_at、受邀邮箱与当前 identity 邮箱一致；
-- 当前 identity 不是有效的平台超管（super-admin 专项 BRX-SA-TENANT-002）
SELECT * FROM sys_tenant WHERE id = :tenantId FOR UPDATE;
-- 校验租户 status 是 ACTIVE 或 TRIAL，且该 identity 在本租户还没有 Member
-- （停用了的成员由有权的人恢复，不经邀请回来）
INSERT INTO sys_tenant_member (tenant_id, identity_id, member_type, status, ...)
  VALUES (:tenantId, :identityId, :targetRole, 'ACTIVE', ...)   -- :targetRole 取自邀请
  RETURNING id INTO :memberId;
INSERT INTO biz_user_profile (tenant_id, member_id, principal_id, ...)
  VALUES (:tenantId, :memberId, NULL, ...);
UPDATE sys_tenant_invitation SET status = 'ACCEPTED', used_at = NOW()
  WHERE id = :invitationId;
INSERT INTO biz_tenant_audit_log (tenant_id, action, ...) VALUES (:tenantId, ...);
COMMIT;
```

流程后面写明和首位所有者的差别：不改租户状态，不占名额，不发布 `TenantFirstOwnerAccepted`；加锁的次序一样，先邀请，后租户。

文首版本改为 6.1.0，兼容代际 `4` 与 `rebaseRequired=true` 不变；新加附录 O"v6.1.0 相对 v6.0.0 的实质变更"，照本节写。

---

## 3. 看过、不用改的

| 位置 | 为什么不改 |
|---|---|
| §5.5 邀请表的其余各列和约束 | 早就认得 `TENANT_MEMBER`。数据库里还缺 `chk_invite_actor`（用途、发起人、目标角色三样对得上），由清单一第 5 点的迁移补上 |
| §9.8.2 的权限码和默认授予 | 邀请、重发、撤销用 `tenant:member:invite`；目标是所有者的，还要 `tenant:owner:transfer`（RFC-004） |
| 发邀请、重发、撤销、看名单 | 都在发起人自己的租户里，不是跨租户访问，不用登记 |
| T-1～T-30、令牌、隔离语义 | 不变 |
| 身份认证 | `BRX-IA-ONBOARD-002` 写的就是"FIRST_OWNER 和后续成员邀请"；`BRX-IA-MFA-004` 已经要求再确认 |
| 平台超管 | `BRX-SA-TENANT-002` 已经写明有效的平台超管不能接受租户邀请 |
| 根、前端 | 再确认由 Dispatcher 对任何 Endpoint 执行（`BRX-RS-SECURITY-015`），不只平台的；页面的规矩不变 |
| `TenantContextCapability` | 负责人同一天同意从蓝图去掉（D429）。要改根的能力目录，随下一次根版本一起改字，不在这份里 |

---

## 4. 员工一侧的再确认，提前做

身份认证 §13 的路线图把"敏感操作再验证（租户一侧）"排在 M2。负责人 2027-01-01 定：提前，放在多租户清单二的最前面（D429）。这不和条款冲突：`BRX-IA-MFA-004` 本来就是 MUST，§13 说的只是先后。

身份认证这次不发新版。别的蓝图按文件名链接它，为路线图里的一行字，超管和前端也要跟着各发一版。§13 的 M2 一行下次发版时改两处：去掉"敏感操作再验证（租户一侧）"；去掉"受邀人页面迁入托管登录"，它在 M1 切片 3 已经做完。

§9.8.2 的新句子从 6.1.0 起是规矩。清单一部署以后、清单二部署以前，邀请同事还不用先再确认；这段时间多租户的实施状态照旧是 `pending`。

---

## 5. 影响、兼容、迁移和退回

- **影响谁**：`platform-tenant` 插件、托管登录页、员工控制台。别的插件、主机和令牌不用改。
- **兼容**：首位所有者的邀请和接受照旧。属于根 §12.2 的"新增向后兼容"，所以是 Minor；没有收紧或放宽任何红线，兼容代际不变。
- **迁移**：一份新的迁移，给邀请表补 `chk_invite_actor`。现有的邀请都是首位所有者的，都符合；有不符合的就停下来报告，不悄悄改（T-19）。
- **退回**：退回上一版以后，已经发出去的成员邀请点开说无效，已经进来的人照常用。重新部署以后再发一次。

---

## 6. 代价

| 什么时候发生 | 后果 | 怎么解决 |
|---|---|---|
| 发起人后来被降级或停用 | 已经发出去、还没接受的邀请照旧有效，最多 7 天 | 成员页列出所有还没接受的邀请，有权的人随时能撤销；谁发的，租户审计里查得到。停用一个人时，要不要把这个人发的一起作废，清单二第 13 点再定 |
| 一位普通同事设好账号，系统把邀请补寄给他 | 平台审计里的动作名仍写着 `FIRST_OWNER_INVITEE_SETUP_FANOUT` | 平台控制台上显示的中文改成"受邀人设好账号，补发邀请" |
| 员工离上次确认超过 15 分钟，要管别人的账号（清单二起） | 多输一次密码和动态码 | 有意的：借着没锁的电脑改不了别人的权限。15 分钟是身份认证 §12 的初始值 |
| 以后要换邀请令牌的哈希算法 | 换的那一刻还没接受的邀请都作废 | 重发一次 |

---

## 7. 没有选的

| 方案 | 为什么不选 |
|---|---|
| 成员邀请另登记两行，另开一个接受入口 | 凭同样的令牌、碰同样的表，规矩写两遍。页面还得先判断走哪个入口，等于听前端说是什么用途，§5.7 第 5 条不许 |
| 合成一封信：打开邀请，当场设好账号 | 更好用，但要改托管页设置账号的流程。身份认证 M2 给员工加 passkey 时，本来就要改这几页，到时候一起看 |
| 先做出来，以后再登记 | §6.4：表外的跨租户访问一律禁止 |
| 在这份里规定邀请的有效期、每天最多发几封 | 是可以调的数值，写在代码和设置里；蓝图只要求"带有效期" |

---

## 8. 审批

需要 architecture-committee、security、SRE 批准。批准范围：§2 的各行和流程，§4 的先后，§5 的分级。

| 角色 | 记录 | 批准时间 |
|---|---|---|
| architecture-committee | `user-authorization:2027-01-01:rfc-025` | 2027-01-01T20:40:00+09:00 |
| security | `user-authorization:2027-01-01:rfc-025` | 2027-01-01T20:40:00+09:00 |
| sre | `user-authorization:2027-01-01:rfc-025` | 2027-01-01T20:40:00+09:00 |
