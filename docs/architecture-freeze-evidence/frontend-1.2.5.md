# Frontend Architecture 1.2.5 Freeze Evidence

> **Domain**: frontend
> **Version**: 1.2.5
> **Architecture state**: Architecture Frozen
> **Implementation status**: not-assessed
> **Rebase required**: false
> **Effective date**: 2026-12-27

## Authority

- Active root: `runtime-shell-3.7.0`
- Decision: `user-authorization:2026-12-27:frontend-1.2.5-freeze`
- Decision background: `docs/rfc/RFC-021-运行壳-端点回答的写法、缺的成员与事务里的外部调用（Draft）.md`, approved under `user-authorization:2026-12-27:rfc-021` (`2026-12-27T07:29:42+09:00`). The freeze of the raw bytes in commit `d90edff0d3e4fb2e0886f509a3f5077e23d0adff` was approved at `2026-12-27T07:29:42+09:00`.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-27:frontend-1.2.5:architecture-committee` | `2026-12-27T07:29:42+09:00` |
| security | `user-authorization:2026-12-27:frontend-1.2.5:security` | `2026-12-27T07:29:42+09:00` |
| sre | `user-authorization:2026-12-27:frontend-1.2.5:sre` | `2026-12-27T07:29:42+09:00` |

## Immutable content

- Path: `docs/v1.2.5-前端架构-设计蓝图.md`
- Raw SHA-256: `3ecfc33fc905c8ce4a029092f42d1097bc2f5cc2ffbe51b4502fbe1bc8add9c4`
- Git blob: `1c2dd0436976bcd89656f0f41a9ef60de01f8c22`
- Git commit: `d90edff0d3e4fb2e0886f509a3f5077e23d0adff`

The commit contains the locked bytes at the registered path.

## State transition

- `frontend-1.2.5`: registered as ACTIVE, `effective=true`, `rebaseRequired=false`
- `frontend-1.2.4`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v1.2.4-前端架构-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `a554e6840a61149eb7291277ca23c1fb56c94a3480bdb212e0d41f5b180e1ea4`
  - Git blob: `bf842bb47b6e924f0f40a0f5d544b12ad3930d61`
- Patch revision under runtime-shell §12.2: the inherited root moves from runtime-shell 3.6.0 to 3.7.0 (RFC-021 §3); the identity-auth link of its head points at 1.1.3 (RFC-009 §3). Rules, red lines, the compatibility epoch (`1`) and `rebaseRequired=false` are unchanged; §9 records the change.

Validator result at registration, with `--require-active --check-instructions --base-ref 43b5a85637b2ef7c34a3dd9d760f91bb9cc06b45`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.7.0, identity-auth=1.1.3, frontend=1.2.5, multi-tenant=5.1.7, super-admin=5.0.3] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
