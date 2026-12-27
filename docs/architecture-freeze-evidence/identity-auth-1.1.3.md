# Identity Auth Architecture 1.1.3 Freeze Evidence

> **Domain**: identity-auth
> **Version**: 1.1.3
> **Architecture state**: Architecture Frozen
> **Implementation status**: pending
> **Rebase required**: false
> **Effective date**: 2026-12-27

## Authority

- Active root: `runtime-shell-3.7.0`
- Decision: `user-authorization:2026-12-27:identity-auth-1.1.3-freeze`
- Decision background: `docs/rfc/RFC-021-运行壳-端点回答的写法、缺的成员与事务里的外部调用（Draft）.md`, approved under `user-authorization:2026-12-27:rfc-021` (`2026-12-27T07:29:42+09:00`). The freeze of the raw bytes in commit `d90edff0d3e4fb2e0886f509a3f5077e23d0adff` was approved at `2026-12-27T07:29:42+09:00`.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-27:identity-auth-1.1.3:architecture-committee` | `2026-12-27T07:29:42+09:00` |
| security | `user-authorization:2026-12-27:identity-auth-1.1.3:security` | `2026-12-27T07:29:42+09:00` |
| sre | `user-authorization:2026-12-27:identity-auth-1.1.3:sre` | `2026-12-27T07:29:42+09:00` |

## Immutable content

- Path: `docs/v1.1.3-身份认证功能最小实现-设计蓝图.md`
- Raw SHA-256: `96b9d5c2b7cd260aaa4a1d2bab2072b3ef6fc4692844fc4f93c2371ea88b7154`
- Git blob: `ae96e0526bab9f3913012de86d8927a5df31a56f`
- Git commit: `d90edff0d3e4fb2e0886f509a3f5077e23d0adff`

The commit contains the locked bytes at the registered path.

## State transition

- `identity-auth-1.1.3`: registered as ACTIVE, `effective=true`, `rebaseRequired=false`
- `identity-auth-1.1.2`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v1.1.2-身份认证功能最小实现-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `b1aa59fffedb76c8f81d10c5de6c3206cd2b0011c5441f521ff80f734ff1bd9d`
  - Git blob: `0ec11feb43502f647b72e3fe10441974458d9c38`
- Patch revision under runtime-shell §12.2: the inherited root moves from runtime-shell 3.6.0 to 3.7.0 (RFC-021 §3). The rules, the red lines, the compatibility epoch (`1`) and `rebaseRequired=false` are unchanged; appendix F records the change.

Validator result at registration, with `--require-active --check-instructions --base-ref 43b5a85637b2ef7c34a3dd9d760f91bb9cc06b45`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.7.0, identity-auth=1.1.3, frontend=1.2.5, multi-tenant=5.1.7, super-admin=5.0.3] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
