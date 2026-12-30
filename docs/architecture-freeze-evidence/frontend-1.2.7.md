# Frontend Architecture 1.2.7 Freeze Evidence

> **Domain**: frontend
> **Version**: 1.2.7
> **Architecture state**: Architecture Frozen
> **Implementation status**: not-assessed
> **Rebase required**: false
> **Effective date**: 2026-12-30

## Authority

- Active root: `runtime-shell-3.8.0`
- Decision: `user-authorization:2026-12-30:frontend-1.2.7-freeze`
- Decision background: `docs/rfc/RFC-022-运行壳-平台控制台看消息（Draft）.md`, approved under `user-authorization:2026-12-29:rfc-022` (`2026-12-29T07:30:07+09:00`). The release of this batch was approved at `2026-12-30T21:17:00+09:00`; the texts in commit `9de6518c201774d8353af002ca64b8276bf5ce3d` are the approved sentences, put in by a script and compared sentence by sentence.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-30:frontend-1.2.7:architecture-committee` | `2026-12-30T21:17:00+09:00` |
| security | `user-authorization:2026-12-30:frontend-1.2.7:security` | `2026-12-30T21:17:00+09:00` |
| sre | `user-authorization:2026-12-30:frontend-1.2.7:sre` | `2026-12-30T21:17:00+09:00` |

## Immutable content

- Path: `docs/v1.2.7-前端架构-设计蓝图.md`
- Raw SHA-256: `fe77c0003219d6781d8c95906793b0ec302969922a567860cf3dadef3634ad88`
- Git blob: `1caa746cc63d78870868c183c5b7ed5655c85e70`
- Git commit: `9de6518c201774d8353af002ca64b8276bf5ce3d`

The commit contains the locked bytes at the registered path.

## State transition

- `frontend-1.2.7`: registered as ACTIVE, `effective=true`, `rebaseRequired=false`
- `frontend-1.2.6`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v1.2.6-前端架构-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `9b1a508c30153bf783953f5f77169eee6e8f52714bdb436e8ffd4e5c66e6db39`
  - Git blob: `f5c2a6e368a2c9c4db32a1e0c9ae46fe2040ecc6`
- Patch revision (runtime-shell §12.2): the inherited root moves from runtime-shell 3.7.0 to 3.8.0 (RFC-022 §6), because the validator requires every ACTIVE specialized blueprint to inherit the ACTIVE root; the identity-auth link of the head points at 1.2.1 (RFC-009 §3). Compatibility epoch remains `1`. Rules and red lines are unchanged; §9 records the change. `rebaseRequired` stays `false`.

Validator result at registration, with `--require-active --check-instructions --base-ref 52c5e52efe744e8137323415f699faeb226df5e3`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.8.0, identity-auth=1.2.1, frontend=1.2.7, multi-tenant=6.0.0, super-admin=5.2.0] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
