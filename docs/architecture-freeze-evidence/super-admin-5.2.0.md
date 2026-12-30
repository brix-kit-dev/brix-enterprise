# Super Admin Architecture 5.2.0 Freeze Evidence

> **Domain**: super-admin
> **Version**: 5.2.0
> **Architecture state**: Architecture Frozen
> **Implementation status**: not-assessed
> **Rebase required**: true
> **Effective date**: 2026-12-30

## Authority

- Active root: `runtime-shell-3.8.0`
- Decision: `user-authorization:2026-12-30:super-admin-5.2.0-freeze`
- Decision background: `docs/rfc/RFC-022-运行壳-平台控制台看消息（Draft）.md` and `docs/rfc/RFC-014-超管-平台权限目录只有一个来源（Draft）.md`, both approved under `user-authorization:2026-12-29:rfc-022` (`2026-12-29T07:30:07+09:00`). The release of this batch was approved at `2026-12-30T21:17:00+09:00`; the texts in commit `9de6518c201774d8353af002ca64b8276bf5ce3d` are the approved sentences, put in by a script and compared sentence by sentence.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-30:super-admin-5.2.0:architecture-committee` | `2026-12-30T21:17:00+09:00` |
| security | `user-authorization:2026-12-30:super-admin-5.2.0:security` | `2026-12-30T21:17:00+09:00` |
| sre | `user-authorization:2026-12-30:super-admin-5.2.0:sre` | `2026-12-30T21:17:00+09:00` |

## Immutable content

- Path: `docs/v5.2.0-平台超管功能最小实现-设计蓝图.md`
- Raw SHA-256: `d8d69132bd146f2f5008edfe2c614fc4c807d0ee1a85484a8dfcc10f12615f8e`
- Git blob: `74f5e9135db1760f542557d7dcc768102d3247ef`
- Git commit: `9de6518c201774d8353af002ca64b8276bf5ce3d`

The commit contains the locked bytes at the registered path.

## State transition

- `super-admin-5.2.0`: registered as ACTIVE, `effective=true`, `rebaseRequired=true`
- `super-admin-5.1.0`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v5.1.0-平台超管功能最小实现-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `d892d5f0e2d82b8a4b96e39d112a2d88c7f246279c0afd64d63de987065102dd`
  - Git blob: `d9196399ee323aad013c3a1d3346dc07b263face`
- Minor revision (runtime-shell §12.2, RFC-022 §3 and §5, RFC-014 §2): a read-only page for messages (`BRX-SA-OWNER-006`, two permissions, two audit actions, three endpoints); `BRX-SA-AUTH-008` makes `PermissionCode` the only source of the platform permission ids and §6 names two endpoints that were live already; the table of §2.1 loses its version column. The inherited root moves from runtime-shell 3.7.0 to 3.8.0 (RFC-022 §6); the identity-auth links point at 1.2.1 and the §18 frontend link at 1.2.7 (RFC-009 §3). Compatibility epoch remains `4`. Red lines are unchanged; §18.0g records the changes. `rebaseRequired` stays `true`.

Validator result at registration, with `--require-active --check-instructions --base-ref 52c5e52efe744e8137323415f699faeb226df5e3`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.8.0, identity-auth=1.2.1, frontend=1.2.7, multi-tenant=6.0.0, super-admin=5.2.0] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
