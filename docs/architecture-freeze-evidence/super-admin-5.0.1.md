# Super Admin Architecture 5.0.1 Freeze Evidence

> **Domain**: super-admin
> **Version**: 5.0.1
> **Architecture state**: Architecture Frozen
> **Implementation status**: not-assessed
> **Rebase required**: true
> **Effective date**: 2026-12-06

## Authority

- Active root: `runtime-shell-3.5.0`
- Decision: `user-authorization:2026-12-06:super-admin-5.0.1-freeze`
- Decision background: `docs/rfc/RFC-016-运行壳-实体映射只写可移植的元数据（Draft）.md`, approved under `user-authorization:2026-12-06:rfc-016` (`2026-12-06T15:01:10+09:00`). The freeze of the raw bytes in commit `babe9e886603d315049f6a0b551ffd5ad4530136` was approved at `2026-12-06T17:20:26+09:00`.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-06:super-admin-5.0.1:architecture-committee` | `2026-12-06T17:20:26+09:00` |
| security | `user-authorization:2026-12-06:super-admin-5.0.1:security` | `2026-12-06T17:20:26+09:00` |
| sre | `user-authorization:2026-12-06:super-admin-5.0.1:sre` | `2026-12-06T17:20:26+09:00` |

## Immutable content

- Path: `docs/v5.0.1-平台超管功能最小实现-设计蓝图.md`
- Raw SHA-256: `1bfcdf0738e05b5515a6b7b02e738c60b7a25930c36a6bea4057bd409765f43b`
- Git blob: `267ae34559c6bfe6166514fa7a4e4cf5215c04a4`
- Git commit: `babe9e886603d315049f6a0b551ffd5ad4530136`

The commit contains the locked bytes at the registered path.

## State transition

- `super-admin-5.0.1`: CANDIDATE → ACTIVE, `effective=true`, `rebaseRequired=true`
- `super-admin-5.0.0`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v5.0.0-平台超管功能最小实现-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `a91c9a23ae008ad5b19f6ec6999edd8a9af99019ba17e3dca7e678a85a7b651c`
  - Git blob: `a86526e1d376e5aa305fe7905b49b04d9546b137`
- Patch revision under runtime-shell §12.2: it inherits runtime-shell 3.5.0 (RFC-016 §4); the identity-auth links of the head and the §18 table point at 1.1.1 and the §18 frontend link at 1.2.3 (RFC-009 §3). Rules, red lines, the compatibility epoch (`4`) and `rebaseRequired=true` are unchanged; §18.0c records the change.

Validator result at registration, with `--require-active --check-instructions --base-ref 9aeccf788fae9ebc1c986f2e1fa26da19f47d6fa`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.5.0, identity-auth=1.1.1, frontend=1.2.3, multi-tenant=5.1.5, super-admin=5.0.1] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
