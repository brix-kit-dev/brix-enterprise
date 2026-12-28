# Identity Auth Architecture 1.2.0 Freeze Evidence

> **Domain**: identity-auth
> **Version**: 1.2.0
> **Architecture state**: Architecture Frozen
> **Implementation status**: pending
> **Rebase required**: false
> **Effective date**: 2026-12-28

## Authority

- Active root: `runtime-shell-3.7.0`
- Decision: `user-authorization:2026-12-28:identity-auth-1.2.0-freeze`
- Decision background: `docs/rfc/RFC-023-身份认证-平台超管只用passkey登录与恢复（Draft）.md`, approved under `user-authorization:2026-12-28:rfc-023` (`2026-12-28T13:56:00+09:00`). The freeze of the raw bytes in commit `6f2bcb0890e5619faff1a572c49e837a78fa2bf6` was approved at `2026-12-28T13:56:00+09:00`.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-28:identity-auth-1.2.0:architecture-committee` | `2026-12-28T13:56:00+09:00` |
| security | `user-authorization:2026-12-28:identity-auth-1.2.0:security` | `2026-12-28T13:56:00+09:00` |
| sre | `user-authorization:2026-12-28:identity-auth-1.2.0:sre` | `2026-12-28T13:56:00+09:00` |

## Immutable content

- Path: `docs/v1.2.0-身份认证功能最小实现-设计蓝图.md`
- Raw SHA-256: `7d83ef45d47f66832110cdca0915ed0ffe4c99f787b12578090a2e05ea7f3458`
- Git blob: `7790e35d3773df512fa490c18541b5a723c8c181`
- Git commit: `6f2bcb0890e5619faff1a572c49e837a78fa2bf6`

The commit contains the locked bytes at the registered path.

## State transition

- `identity-auth-1.2.0`: registered as ACTIVE, `effective=true`, `rebaseRequired=false`
- `identity-auth-1.1.3`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v1.1.3-身份认证功能最小实现-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `96b9d5c2b7cd260aaa4a1d2bab2072b3ef6fc4692844fc4f93c2371ea88b7154`
  - Git blob: `ae96e0526bab9f3913012de86d8927a5df31a56f`
- Minor revision (runtime-shell §12.2, RFC-023 §2): platform administrators sign in and recover with passkeys only, without a password or TOTP; recovery codes, a reset by another administrator and an operator's setup link all send the one-time setup link to the registered mailbox. The inherited root stays 3.7.0. Compatibility epoch remains `1`. Red lines are unchanged; appendix G records the changes. `rebaseRequired` stays `false`.

Validator result at registration, with `--require-active --check-instructions --base-ref 459b77d84fb932632e8c1e67d933127ca1f8c1f4`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.7.0, identity-auth=1.2.0, frontend=1.2.6, multi-tenant=5.1.8, super-admin=5.1.0] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
