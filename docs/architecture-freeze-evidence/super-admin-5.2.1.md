# Super Admin Architecture 5.2.1 Freeze Evidence

> **Domain**: super-admin
> **Version**: 5.2.1
> **Architecture state**: Architecture Frozen
> **Implementation status**: not-assessed
> **Rebase required**: true
> **Effective date**: 2027-01-01

## Authority

- Active root: `runtime-shell-3.8.0`
- Decision: `user-authorization:2027-01-01:super-admin-5.2.1-freeze`
- Decision background: `docs/rfc/RFC-024-超管-旧密码登录的列与审计的理由（Draft）.md`, approved under `user-authorization:2027-01-01:rfc-024` (`2027-01-01T02:03:52+09:00`). The release was approved with it; the text in commit `fe45f880f251f4f5401b63ff7a6232f0f7f45ed5` has the approved words, put in by a script and compared sentence by sentence.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2027-01-01:super-admin-5.2.1:architecture-committee` | `2027-01-01T02:03:52+09:00` |
| security | `user-authorization:2027-01-01:super-admin-5.2.1:security` | `2027-01-01T02:03:52+09:00` |
| sre | `user-authorization:2027-01-01:super-admin-5.2.1:sre` | `2027-01-01T02:03:52+09:00` |

## Immutable content

- Path: `docs/v5.2.1-平台超管功能最小实现-设计蓝图.md`
- Raw SHA-256: `7b42a78576841a26a948fae7d502c19db2e0b7099cbcb3265cfe50a2ca78e638`
- Git blob: `e604d227b18ee93b2b2614b67e792596ed205ab3`
- Git commit: `fe45f880f251f4f5401b63ff7a6232f0f7f45ed5`

The commit contains the locked bytes at the registered path.

## State transition

- `super-admin-5.2.1`: registered as ACTIVE, `effective=true`, `rebaseRequired=true`
- `super-admin-5.2.0`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v5.2.0-平台超管功能最小实现-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `d8d69132bd146f2f5008edfe2c614fc4c807d0ee1a85484a8dfcc10f12615f8e`
  - Git blob: `74f5e9135db1760f542557d7dcc768102d3247ef`
- Patch revision (runtime-shell §12.2, RFC-024 §2), wording only: §3.2 no longer asks for `password_updated_at`, `failed_login_count` and `locked_until` in `sys_identity`, which belonged to the platform login with a password, and says that a later migration removes the two that exist; the `actorIdentityId` row of §5 says which operations record what: a reset and an operator's setup link the reason and how the person was confirmed, a revocation the reason. The inherited root stays 3.8.0. Compatibility epoch remains `4`. Rules, interfaces, permissions, audit actions and red lines are unchanged; §18.0h records the changes. `rebaseRequired` stays `true`.

Validator result at registration, with `--require-active --check-instructions --base-ref b9d73d4e9ff975e85a5c0bd6b986d9df0ee14f89`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.8.0, identity-auth=1.2.1, frontend=1.2.7, multi-tenant=6.0.0, super-admin=5.2.1] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
