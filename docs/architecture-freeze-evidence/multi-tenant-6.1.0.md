# Multi-Tenant Architecture 6.1.0 Freeze Evidence

> **Domain**: multi-tenant
> **Version**: 6.1.0
> **Architecture state**: Architecture Frozen
> **Implementation status**: pending
> **Rebase required**: true
> **Effective date**: 2027-01-01

## Authority

- Active root: `runtime-shell-3.8.0`
- Decision: `user-authorization:2027-01-01:multi-tenant-6.1.0-freeze`
- Decision background: `docs/rfc/RFC-025-多租户-后续成员的邀请与接受（Draft）.md`, approved under `user-authorization:2027-01-01:rfc-025` (`2027-01-01T20:40:00+09:00`). The release was approved with it; the text in commit `7f5072222c228b3cbff4850d63f10cf49a380d76` has the approved words, put in by a script and compared sentence by sentence.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2027-01-01:multi-tenant-6.1.0:architecture-committee` | `2027-01-01T20:40:00+09:00` |
| security | `user-authorization:2027-01-01:multi-tenant-6.1.0:security` | `2027-01-01T20:40:00+09:00` |
| sre | `user-authorization:2027-01-01:multi-tenant-6.1.0:sre` | `2027-01-01T20:40:00+09:00` |

## Immutable content

- Path: `docs/v6.1.0-多租户功能最小实现-设计蓝图.md`
- Raw SHA-256: `5ad978dae62591567e518d416ca549448620294cf5aa06e3a0357a1777882f5f`
- Git blob: `bc7ccc32436906f4b3b325144802fefc5efbc1f2`
- Git commit: `7f5072222c228b3cbff4850d63f10cf49a380d76`

The commit contains the locked bytes at the registered path.

## State transition

- `multi-tenant-6.1.0`: registered as ACTIVE, `effective=true`, `rebaseRequired=true`
- `multi-tenant-6.0.0`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v6.0.0-多租户功能最小实现-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `2ec6fe4917c993b76c7b2ee9d7667b893845fc525e7e288c18314691f4ae1f14`
  - Git blob: `90c82bb42e5b564885c600f806ad57c012d59355`
- Minor revision (runtime-shell §12.2, RFC-025 §2): the two registered cross-tenant accesses of the first owner's invitation (§6.4) hold for the invitations of later members, too; §5.7 and `BRX-TENANT-ENTRY-005` say how a later member accepts, through the one entry that both purposes share; §9.8.2 names the operations inside a tenant that need re-authentication (`BRX-IA-MFA-004`); §5.5 drops the column `token_verifier_version`, which was never built; §0.4 gets the acceptance item I12. The inherited root stays 3.8.0. Compatibility epoch remains `4`. T-1 to T-30, tokens, isolation, permission codes and their default grants are unchanged; appendix O records the changes. `rebaseRequired` stays `true`.

Validator result at registration, with `--require-active --check-instructions --base-ref 1c47675953830b9e81286cb72a92eeed96178266`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.8.0, identity-auth=1.2.1, frontend=1.2.7, multi-tenant=6.1.0, super-admin=5.2.1] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
