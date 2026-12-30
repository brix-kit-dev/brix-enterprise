# Multi Tenant Architecture 6.0.0 Freeze Evidence

> **Domain**: multi-tenant
> **Version**: 6.0.0
> **Architecture state**: Architecture Frozen
> **Implementation status**: pending
> **Rebase required**: true
> **Effective date**: 2026-12-30

## Authority

- Active root: `runtime-shell-3.8.0`
- Decision: `user-authorization:2026-12-30:multi-tenant-6.0.0-freeze`
- Decision background: `docs/rfc/RFC-022-运行壳-平台控制台看消息（Draft）.md`, approved under `user-authorization:2026-12-29:rfc-022` (`2026-12-29T07:30:07+09:00`). The release of this batch was approved at `2026-12-30T21:17:00+09:00`; the texts in commit `9de6518c201774d8353af002ca64b8276bf5ce3d` are the approved sentences, put in by a script and compared sentence by sentence.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-30:multi-tenant-6.0.0:architecture-committee` | `2026-12-30T21:17:00+09:00` |
| security | `user-authorization:2026-12-30:multi-tenant-6.0.0:security` | `2026-12-30T21:17:00+09:00` |
| sre | `user-authorization:2026-12-30:multi-tenant-6.0.0:sre` | `2026-12-30T21:17:00+09:00` |

## Immutable content

- Path: `docs/v6.0.0-多租户功能最小实现-设计蓝图.md`
- Raw SHA-256: `2ec6fe4917c993b76c7b2ee9d7667b893845fc525e7e288c18314691f4ae1f14`
- Git blob: `90c82bb42e5b564885c600f806ad57c012d59355`
- Git commit: `9de6518c201774d8353af002ca64b8276bf5ce3d`

The commit contains the locked bytes at the registered path.

## State transition

- `multi-tenant-6.0.0`: registered as ACTIVE, `effective=true`, `rebaseRequired=true`
- `multi-tenant-5.1.8`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v5.1.8-多租户功能最小实现-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `004588acaabb7b1fa00f786f44cba60372d7c865d1375188ccfa4a5caccb82d8`
  - Git blob: `8457826bf6928be9f3cb1c8371b6c7128c3c5061`
- Major revision (runtime-shell §12.2, RFC-022 §4 and §8): red line T-3 is relaxed in one place. The platform reads messages through the message view of the Runtime, read-only, approved in the allowlist and recorded in the platform audit; §6.4 registers `platform-message-view`. RFC-022 §5 corrects old texts (error codes that were never used, refresh tokens that are random values, a capability that is deleted) and registers `effectivePermissions` in `BRX-TENANT-CONTRACT-007`; the inherited root moves from runtime-shell 3.7.0 to 3.8.0 (RFC-022 §6); the identity-auth link of the head points at 1.2.1 (RFC-009 §3). Compatibility epoch changes from `3` to `4`: nobody has to change anything, what was allowed stays allowed (RFC-022 §8 holds the migration plan and the notice period). DDL, the numbers T-1 to T-30, token claims, the permission catalog and default grants are unchanged; appendix N records the changes. `rebaseRequired` stays `true`.
- The gate `operational-message-view-test` comes with the code (message page, point 3). Until it passes, the HOST group stays `missing-blocking` (GOVERNANCE-012); no exemption is registered (RFC-022 §7).

Validator result at registration, with `--require-active --check-instructions --base-ref 52c5e52efe744e8137323415f699faeb226df5e3`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.8.0, identity-auth=1.2.1, frontend=1.2.7, multi-tenant=6.0.0, super-admin=5.2.0] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
