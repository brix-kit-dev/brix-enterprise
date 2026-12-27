# Super Admin Architecture 5.0.3 Freeze Evidence

> **Domain**: super-admin
> **Version**: 5.0.3
> **Architecture state**: Architecture Frozen
> **Implementation status**: not-assessed
> **Rebase required**: true
> **Effective date**: 2026-12-27

## Authority

- Active root: `runtime-shell-3.7.0`
- Decision: `user-authorization:2026-12-27:super-admin-5.0.3-freeze`
- Decision background: `docs/rfc/RFC-021-运行壳-端点回答的写法、缺的成员与事务里的外部调用（Draft）.md`, approved under `user-authorization:2026-12-27:rfc-021` (`2026-12-27T07:29:42+09:00`). The freeze of the raw bytes in commit `d90edff0d3e4fb2e0886f509a3f5077e23d0adff` was approved at `2026-12-27T07:29:42+09:00`.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-27:super-admin-5.0.3:architecture-committee` | `2026-12-27T07:29:42+09:00` |
| security | `user-authorization:2026-12-27:super-admin-5.0.3:security` | `2026-12-27T07:29:42+09:00` |
| sre | `user-authorization:2026-12-27:super-admin-5.0.3:sre` | `2026-12-27T07:29:42+09:00` |

## Immutable content

- Path: `docs/v5.0.3-平台超管功能最小实现-设计蓝图.md`
- Raw SHA-256: `0116a453268116feb6b868ece15e9b6647545ebbc4142dc48182aee461d91d26`
- Git blob: `db1aa2b75a27f55607bdcf294ac80c11d4507784`
- Git commit: `d90edff0d3e4fb2e0886f509a3f5077e23d0adff`

The commit contains the locked bytes at the registered path.

## State transition

- `super-admin-5.0.3`: registered as ACTIVE, `effective=true`, `rebaseRequired=true`
- `super-admin-5.0.2`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v5.0.2-平台超管功能最小实现-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `7e6279e9f3ba0ca0835129b46816aae39321d58ec20cb817d5d1941d18a547ac`
  - Git blob: `09bb23753a38dbe2284878c724bf8de97d317a48`
- Patch revision under runtime-shell §12.2: the inherited root moves from runtime-shell 3.6.0 to 3.7.0 (RFC-021 §3); the identity-auth links of the head and the §18 table point at 1.1.3 and the §18 frontend link at 1.2.5 (RFC-009 §3). Rules, red lines, the compatibility epoch (`4`) and `rebaseRequired=true` are unchanged; §18.0e records the change.

Validator result at registration, with `--require-active --check-instructions --base-ref 43b5a85637b2ef7c34a3dd9d760f91bb9cc06b45`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.7.0, identity-auth=1.1.3, frontend=1.2.5, multi-tenant=5.1.7, super-admin=5.0.3] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
