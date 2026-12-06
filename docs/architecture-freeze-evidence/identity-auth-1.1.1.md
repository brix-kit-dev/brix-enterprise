# Identity Auth Architecture 1.1.1 Freeze Evidence

> **Domain**: identity-auth
> **Version**: 1.1.1
> **Architecture state**: Architecture Frozen
> **Implementation status**: pending
> **Rebase required**: false
> **Effective date**: 2026-12-06

## Authority

- Active root: `runtime-shell-3.5.0`
- Decision: `user-authorization:2026-12-06:identity-auth-1.1.1-freeze`
- Decision background: `docs/rfc/RFC-016-运行壳-实体映射只写可移植的元数据（Draft）.md`, approved under `user-authorization:2026-12-06:rfc-016` (`2026-12-06T15:01:10+09:00`). The freeze of the raw bytes in commit `babe9e886603d315049f6a0b551ffd5ad4530136` was approved at `2026-12-06T17:20:26+09:00`.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-06:identity-auth-1.1.1:architecture-committee` | `2026-12-06T17:20:26+09:00` |
| security | `user-authorization:2026-12-06:identity-auth-1.1.1:security` | `2026-12-06T17:20:26+09:00` |
| sre | `user-authorization:2026-12-06:identity-auth-1.1.1:sre` | `2026-12-06T17:20:26+09:00` |

## Immutable content

- Path: `docs/v1.1.1-身份认证功能最小实现-设计蓝图.md`
- Raw SHA-256: `bc339aab1c9ce25a9abb9323818b0620fd41fde9bc0e2495992724b1ff26ab7c`
- Git blob: `eef2efe1b57781b7de2698546484938114b653c2`
- Git commit: `babe9e886603d315049f6a0b551ffd5ad4530136`

The commit contains the locked bytes at the registered path.

## State transition

- `identity-auth-1.1.1`: CANDIDATE → ACTIVE, `effective=true`, `rebaseRequired=false`
- `identity-auth-1.1.0`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v1.1.0-身份认证功能最小实现-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `dd2d1cd16d9ec264d8c0e36b856032bec57942e4eb570df040272d50bb6e79c1`
  - Git blob: `4c3a76e9c4382bc6687ddf9f48088e598c998d90`
- Patch revision under runtime-shell §12.2: the inherited root moves from runtime-shell 3.4.0 to 3.5.0 (RFC-016 §4). The rules, the red lines, the compatibility epoch (`1`) and `rebaseRequired=false` are unchanged; appendix D records the change.

Validator result at registration, with `--require-active --check-instructions --base-ref 9aeccf788fae9ebc1c986f2e1fa26da19f47d6fa`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.5.0, identity-auth=1.1.1, frontend=1.2.3, multi-tenant=5.1.5, super-admin=5.0.1] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
