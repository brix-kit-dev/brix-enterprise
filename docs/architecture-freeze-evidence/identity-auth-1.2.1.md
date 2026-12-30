# Identity Auth Architecture 1.2.1 Freeze Evidence

> **Domain**: identity-auth
> **Version**: 1.2.1
> **Architecture state**: Architecture Frozen
> **Implementation status**: pending
> **Rebase required**: false
> **Effective date**: 2026-12-30

## Authority

- Active root: `runtime-shell-3.8.0`
- Decision: `user-authorization:2026-12-30:identity-auth-1.2.1-freeze`
- Decision background: `docs/rfc/RFC-022-运行壳-平台控制台看消息（Draft）.md`, approved under `user-authorization:2026-12-29:rfc-022` (`2026-12-29T07:30:07+09:00`). The release of this batch was approved at `2026-12-30T21:17:00+09:00`; the texts in commit `9de6518c201774d8353af002ca64b8276bf5ce3d` are the approved sentences, put in by a script and compared sentence by sentence.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-30:identity-auth-1.2.1:architecture-committee` | `2026-12-30T21:17:00+09:00` |
| security | `user-authorization:2026-12-30:identity-auth-1.2.1:security` | `2026-12-30T21:17:00+09:00` |
| sre | `user-authorization:2026-12-30:identity-auth-1.2.1:sre` | `2026-12-30T21:17:00+09:00` |

## Immutable content

- Path: `docs/v1.2.1-身份认证功能最小实现-设计蓝图.md`
- Raw SHA-256: `06ee3b5ddf69a5be95738f762021fb6d4fdbebe051e71f99d710dc9f1db44c71`
- Git blob: `ddb5467929396e34026357cfbe0d6d6a3f65169f`
- Git commit: `9de6518c201774d8353af002ca64b8276bf5ce3d`

The commit contains the locked bytes at the registered path.

## State transition

- `identity-auth-1.2.1`: registered as ACTIVE, `effective=true`, `rebaseRequired=false`
- `identity-auth-1.2.0`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v1.2.0-身份认证功能最小实现-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `7d83ef45d47f66832110cdca0915ed0ffe4c99f787b12578090a2e05ea7f3458`
  - Git blob: `7790e35d3773df512fa490c18541b5a723c8c181`
- Patch revision (runtime-shell §12.2, RFC-022 §3.1): `BRX-IA-MFA-004` names reading the payload of a message among the operations that need re-authentication, as super-admin `BRX-SA-AUTH-007` does; the inherited root moves from runtime-shell 3.7.0 to 3.8.0 (RFC-022 §6). Compatibility epoch remains `1`. The other rules and the red lines are unchanged; appendix H records the change. `rebaseRequired` stays `false`.

Validator result at registration, with `--require-active --check-instructions --base-ref 52c5e52efe744e8137323415f699faeb226df5e3`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.8.0, identity-auth=1.2.1, frontend=1.2.7, multi-tenant=6.0.0, super-admin=5.2.0] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
