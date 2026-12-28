# Frontend Architecture 1.2.6 Freeze Evidence

> **Domain**: frontend
> **Version**: 1.2.6
> **Architecture state**: Architecture Frozen
> **Implementation status**: not-assessed
> **Rebase required**: false
> **Effective date**: 2026-12-28

## Authority

- Active root: `runtime-shell-3.7.0`
- Decision: `user-authorization:2026-12-28:frontend-1.2.6-freeze`
- Decision background: `docs/rfc/RFC-023-身份认证-平台超管只用passkey登录与恢复（Draft）.md`, approved under `user-authorization:2026-12-28:rfc-023` (`2026-12-28T13:56:00+09:00`). The freeze of the raw bytes in commit `6f2bcb0890e5619faff1a572c49e837a78fa2bf6` was approved at `2026-12-28T13:56:00+09:00`.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-28:frontend-1.2.6:architecture-committee` | `2026-12-28T13:56:00+09:00` |
| security | `user-authorization:2026-12-28:frontend-1.2.6:security` | `2026-12-28T13:56:00+09:00` |
| sre | `user-authorization:2026-12-28:frontend-1.2.6:sre` | `2026-12-28T13:56:00+09:00` |

## Immutable content

- Path: `docs/v1.2.6-前端架构-设计蓝图.md`
- Raw SHA-256: `9b1a508c30153bf783953f5f77169eee6e8f52714bdb436e8ffd4e5c66e6db39`
- Git blob: `f5c2a6e368a2c9c4db32a1e0c9ae46fe2040ecc6`
- Git commit: `6f2bcb0890e5619faff1a572c49e837a78fa2bf6`

The commit contains the locked bytes at the registered path.

## State transition

- `frontend-1.2.6`: registered as ACTIVE, `effective=true`, `rebaseRequired=false`
- `frontend-1.2.5`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v1.2.5-前端架构-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `3ecfc33fc905c8ce4a029092f42d1097bc2f5cc2ffbe51b4502fbe1bc8add9c4`
  - Git blob: `1c2dd0436976bcd89656f0f41a9ef60de01f8c22`
- Patch revision (runtime-shell §12.2): the identity-auth link of the head points at 1.2.0 (RFC-009 §3, RFC-023 §6). The inherited root stays 3.7.0. Compatibility epoch remains `1`. Rules and red lines are unchanged; §9 records the change. `rebaseRequired` stays `false`.

Validator result at registration, with `--require-active --check-instructions --base-ref 459b77d84fb932632e8c1e67d933127ca1f8c1f4`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.7.0, identity-auth=1.2.0, frontend=1.2.6, multi-tenant=5.1.8, super-admin=5.1.0] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
