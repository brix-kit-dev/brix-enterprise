# Multi Tenant Architecture 5.1.8 Freeze Evidence

> **Domain**: multi-tenant
> **Version**: 5.1.8
> **Architecture state**: Architecture Frozen
> **Implementation status**: pending
> **Rebase required**: true
> **Effective date**: 2026-12-28

## Authority

- Active root: `runtime-shell-3.7.0`
- Decision: `user-authorization:2026-12-28:multi-tenant-5.1.8-freeze`
- Decision background: `docs/rfc/RFC-023-身份认证-平台超管只用passkey登录与恢复（Draft）.md`, approved under `user-authorization:2026-12-28:rfc-023` (`2026-12-28T13:56:00+09:00`). The freeze of the raw bytes in commit `6f2bcb0890e5619faff1a572c49e837a78fa2bf6` was approved at `2026-12-28T13:56:00+09:00`.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-28:multi-tenant-5.1.8:architecture-committee` | `2026-12-28T13:56:00+09:00` |
| security | `user-authorization:2026-12-28:multi-tenant-5.1.8:security` | `2026-12-28T13:56:00+09:00` |
| sre | `user-authorization:2026-12-28:multi-tenant-5.1.8:sre` | `2026-12-28T13:56:00+09:00` |

## Immutable content

- Path: `docs/v5.1.8-多租户功能最小实现-设计蓝图.md`
- Raw SHA-256: `004588acaabb7b1fa00f786f44cba60372d7c865d1375188ccfa4a5caccb82d8`
- Git blob: `8457826bf6928be9f3cb1c8371b6c7128c3c5061`
- Git commit: `6f2bcb0890e5619faff1a572c49e837a78fa2bf6`

The commit contains the locked bytes at the registered path.

## State transition

- `multi-tenant-5.1.8`: registered as ACTIVE, `effective=true`, `rebaseRequired=true`
- `multi-tenant-5.1.7`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v5.1.7-多租户功能最小实现-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `521cb4885c10ecc073a7f3a248e829f95a0f01ce544e696319cba9daf3b50f48`
  - Git blob: `8c1f8d54d0957c171fe96f0a33bff96d60c28885`
- Patch revision (runtime-shell §12.2): §6.1 registers two more global tables, `sys_platform_passkey` and `sys_platform_recovery_code` (RFC-023 §3.1); the identity-auth link of the head points at 1.2.0 (RFC-009 §3). The inherited root stays 3.7.0. Compatibility epoch remains `3`. DDL, red lines T-1 to T-30, token structure, the permission catalog and default grants, and the §6.4 cross-tenant register are unchanged; appendix M records the change. `rebaseRequired` stays `true`.

Validator result at registration, with `--require-active --check-instructions --base-ref 459b77d84fb932632e8c1e67d933127ca1f8c1f4`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.7.0, identity-auth=1.2.0, frontend=1.2.6, multi-tenant=5.1.8, super-admin=5.1.0] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
