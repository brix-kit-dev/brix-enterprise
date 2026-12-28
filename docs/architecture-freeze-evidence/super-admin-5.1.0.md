# Super Admin Architecture 5.1.0 Freeze Evidence

> **Domain**: super-admin
> **Version**: 5.1.0
> **Architecture state**: Architecture Frozen
> **Implementation status**: not-assessed
> **Rebase required**: true
> **Effective date**: 2026-12-28

## Authority

- Active root: `runtime-shell-3.7.0`
- Decision: `user-authorization:2026-12-28:super-admin-5.1.0-freeze`
- Decision background: `docs/rfc/RFC-023-身份认证-平台超管只用passkey登录与恢复（Draft）.md`, approved under `user-authorization:2026-12-28:rfc-023` (`2026-12-28T13:56:00+09:00`). The freeze of the raw bytes in commit `6f2bcb0890e5619faff1a572c49e837a78fa2bf6` was approved at `2026-12-28T13:56:00+09:00`.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-28:super-admin-5.1.0:architecture-committee` | `2026-12-28T13:56:00+09:00` |
| security | `user-authorization:2026-12-28:super-admin-5.1.0:security` | `2026-12-28T13:56:00+09:00` |
| sre | `user-authorization:2026-12-28:super-admin-5.1.0:sre` | `2026-12-28T13:56:00+09:00` |

## Immutable content

- Path: `docs/v5.1.0-平台超管功能最小实现-设计蓝图.md`
- Raw SHA-256: `d892d5f0e2d82b8a4b96e39d112a2d88c7f246279c0afd64d63de987065102dd`
- Git blob: `d9196399ee323aad013c3a1d3346dc07b263face`
- Git commit: `6f2bcb0890e5619faff1a572c49e837a78fa2bf6`

The commit contains the locked bytes at the registered path.

## State transition

- `super-admin-5.1.0`: registered as ACTIVE, `effective=true`, `rebaseRequired=true`
- `super-admin-5.0.3`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v5.0.3-平台超管功能最小实现-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `0116a453268116feb6b868ece15e9b6647545ebbc4142dc48182aee461d91d26`
  - Git blob: `db1aa2b75a27f55607bdcf294ac80c11d4507784`
- Minor revision (runtime-shell §12.2, RFC-023 §3): platform administrators have no password and no TOTP; a reset ends the platform's credentials and sessions only; re-authentication (`BRX-SA-AUTH-007`) covers cross-tenant writes; two tables hold the passkeys and the hashes of the recovery codes. The identity-auth links point at 1.2.0 and the §18 frontend link at 1.2.6 (RFC-009 §3). The inherited root stays 3.7.0. Compatibility epoch remains `4`. Red lines are unchanged; §18.0f records the changes. RFC-014 comes with RFC-022. `rebaseRequired` stays `true`.

Validator result at registration, with `--require-active --check-instructions --base-ref 459b77d84fb932632e8c1e67d933127ca1f8c1f4`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.7.0, identity-auth=1.2.0, frontend=1.2.6, multi-tenant=5.1.8, super-admin=5.1.0] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
