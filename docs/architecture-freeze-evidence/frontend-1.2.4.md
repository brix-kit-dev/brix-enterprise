# Frontend Architecture 1.2.4 Freeze Evidence

> **Domain**: frontend
> **Version**: 1.2.4
> **Architecture state**: Architecture Frozen
> **Implementation status**: not-assessed
> **Rebase required**: false
> **Effective date**: 2026-12-12

## Authority

- Active root: `runtime-shell-3.6.0`
- Decision: `user-authorization:2026-12-12:frontend-1.2.4-freeze`
- Decision background: `docs/rfc/RFC-019-运行壳-载荷的写法、发布时校验与大小上限（Draft）.md`, approved under `user-authorization:2026-12-11:rfc-019` (`2026-12-11T20:18:34+09:00`). The freeze of the raw bytes in commit `5e6468e6e339b6ed94dd101644fcbba8593dcba5` was approved at `2026-12-12T10:05:53+09:00`.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-12:frontend-1.2.4:architecture-committee` | `2026-12-12T10:05:53+09:00` |
| security | `user-authorization:2026-12-12:frontend-1.2.4:security` | `2026-12-12T10:05:53+09:00` |
| sre | `user-authorization:2026-12-12:frontend-1.2.4:sre` | `2026-12-12T10:05:53+09:00` |

## Immutable content

- Path: `docs/v1.2.4-前端架构-设计蓝图.md`
- Raw SHA-256: `a554e6840a61149eb7291277ca23c1fb56c94a3480bdb212e0d41f5b180e1ea4`
- Git blob: `bf842bb47b6e924f0f40a0f5d544b12ad3930d61`
- Git commit: `5e6468e6e339b6ed94dd101644fcbba8593dcba5`

The commit contains the locked bytes at the registered path.

## State transition

- `frontend-1.2.4`: CANDIDATE → ACTIVE, `effective=true`, `rebaseRequired=false`
- `frontend-1.2.3`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v1.2.3-前端架构-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `7225bcb1e1abb852c8b344d0c326dc359b80967d8116564d7e27c6b921253237`
  - Git blob: `7dd74bea5bcfb23e31170f9666ec8ff9925f4a5e`
- Patch revision under runtime-shell §12.2: it inherits runtime-shell 3.6.0 (RFC-019 §3) and the identity-auth link of its head points at 1.1.2 (RFC-009 §3). Rules, red lines, the compatibility epoch (`1`) and `rebaseRequired=false` are unchanged; §9 records the change.

Validator result at registration, with `--require-active --check-instructions --base-ref 5bc74ca224d96e66e83ac70478445583e2fd649f`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.6.0, identity-auth=1.1.2, frontend=1.2.4, multi-tenant=5.1.6, super-admin=5.0.2] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
