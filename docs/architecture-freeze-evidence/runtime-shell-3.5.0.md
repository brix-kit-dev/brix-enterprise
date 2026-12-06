# Runtime Shell Architecture 3.5.0 Freeze Evidence

> **Domain**: runtime-shell
> **Version**: 3.5.0
> **Architecture state**: Architecture Frozen
> **Implementation status**: non-conformant
> **Rebase required**: false
> **Effective date**: 2026-12-06

## Authority

- Active root: `runtime-shell-3.5.0`
- Decision: `user-authorization:2026-12-06:runtime-shell-3.5.0-freeze`
- Decision background: `docs/rfc/RFC-016-运行壳-实体映射只写可移植的元数据（Draft）.md`, approved under `user-authorization:2026-12-06:rfc-016` (`2026-12-06T15:01:10+09:00`); `docs/rfc/RFC-017-运行壳-插件api构件只依赖契约（Draft）.md`, approved under `user-authorization:2026-12-06:rfc-017` (`2026-12-06T15:01:10+09:00`); `docs/rfc/RFC-018-运行壳-插件之外的构件也声明moduleKind（Draft）.md`, approved under `user-authorization:2026-12-06:rfc-018` (`2026-12-06T15:01:10+09:00`). The freeze of the raw bytes in commit `babe9e886603d315049f6a0b551ffd5ad4530136` was approved at `2026-12-06T17:20:26+09:00`.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-06:runtime-shell-3.5.0:architecture-committee` | `2026-12-06T17:20:26+09:00` |
| security | `user-authorization:2026-12-06:runtime-shell-3.5.0:security` | `2026-12-06T17:20:26+09:00` |
| sre | `user-authorization:2026-12-06:runtime-shell-3.5.0:sre` | `2026-12-06T17:20:26+09:00` |

## Immutable content

- Path: `docs/v3.5.0-运行壳架构设计蓝图.md`
- Raw SHA-256: `0561c5c326a2e8de74403ff0132989d78c619f21285fb93dee9aa17fff4d1b83`
- Git blob: `c058b8e3c4ba7c228d4da2e5b247b927bb56957b`
- Git commit: `babe9e886603d315049f6a0b551ffd5ad4530136`

The commit contains the locked bytes at the registered path.

## State transition

- `runtime-shell-3.5.0`: CANDIDATE → ACTIVE, `effective=true`, `rebaseRequired=false`
- `runtime-shell-3.4.0`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v3.4.0-运行壳架构设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `0f7d7b7bad58354dc5228d91c7ac42772e0199e072d3935111a5cc9df17a96d8`
  - Git blob: `cfba349a55f73fab04b70b8f4531b18c83ac3d90`
- Minor revision under runtime-shell 3.4.0 §12.2 (RFC-016, RFC-017, RFC-018). The compatibility epoch stays `1`. v3.5.0 rewrites DATA-024 (§7.2: no database text in the mapping, long content through the `length` of `Column`, a closed list of association annotations, judged by what a class writes itself), the constraint of MANIFEST-006 and red line A-14; adds MANIFEST-032 (the dependencies of a `plugin-api` artifact are a closed list) and MANIFEST-033 (where an artifact outside the plugin and operational modules declares its moduleKind) in §5.2 and red line A-28 in §11.1; adds a sentence each to LAYER-004 and LAYER-005 (§3); syncs appendix A; updates the specialized versions of §0.6, appendix A and appendix B (RFC-016 §4) and records the ruling in BRX-RS-GOVERNANCE-028. The rest of the text is v3.4.0.

Validator result at registration, with `--require-active --check-instructions --base-ref 9aeccf788fae9ebc1c986f2e1fa26da19f47d6fa`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.5.0, identity-auth=1.1.1, frontend=1.2.3, multi-tenant=5.1.5, super-admin=5.0.1] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
