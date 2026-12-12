# Identity Auth Architecture 1.1.2 Freeze Evidence

> **Domain**: identity-auth
> **Version**: 1.1.2
> **Architecture state**: Architecture Frozen
> **Implementation status**: pending
> **Rebase required**: false
> **Effective date**: 2026-12-12

## Authority

- Active root: `runtime-shell-3.6.0`
- Decision: `user-authorization:2026-12-12:identity-auth-1.1.2-freeze`
- Decision background: `docs/rfc/RFC-019-运行壳-载荷的写法、发布时校验与大小上限（Draft）.md`, approved under `user-authorization:2026-12-11:rfc-019` (`2026-12-11T20:18:34+09:00`). The freeze of the raw bytes in commit `5e6468e6e339b6ed94dd101644fcbba8593dcba5` was approved at `2026-12-12T10:05:53+09:00`.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-12:identity-auth-1.1.2:architecture-committee` | `2026-12-12T10:05:53+09:00` |
| security | `user-authorization:2026-12-12:identity-auth-1.1.2:security` | `2026-12-12T10:05:53+09:00` |
| sre | `user-authorization:2026-12-12:identity-auth-1.1.2:sre` | `2026-12-12T10:05:53+09:00` |

## Immutable content

- Path: `docs/v1.1.2-身份认证功能最小实现-设计蓝图.md`
- Raw SHA-256: `b1aa59fffedb76c8f81d10c5de6c3206cd2b0011c5441f521ff80f734ff1bd9d`
- Git blob: `0ec11feb43502f647b72e3fe10441974458d9c38`
- Git commit: `5e6468e6e339b6ed94dd101644fcbba8593dcba5`

The commit contains the locked bytes at the registered path.

## State transition

- `identity-auth-1.1.2`: CANDIDATE → ACTIVE, `effective=true`, `rebaseRequired=false`
- `identity-auth-1.1.1`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v1.1.1-身份认证功能最小实现-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `bc339aab1c9ce25a9abb9323818b0620fd41fde9bc0e2495992724b1ff26ab7c`
  - Git blob: `eef2efe1b57781b7de2698546484938114b653c2`
- Patch revision under runtime-shell §12.2: the inherited root moves from runtime-shell 3.5.0 to 3.6.0 (RFC-019 §3). The rules, the red lines, the compatibility epoch (`1`) and `rebaseRequired=false` are unchanged; appendix E records the change.

Validator result at registration, with `--require-active --check-instructions --base-ref 5bc74ca224d96e66e83ac70478445583e2fd649f`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.6.0, identity-auth=1.1.2, frontend=1.2.4, multi-tenant=5.1.6, super-admin=5.0.2] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
