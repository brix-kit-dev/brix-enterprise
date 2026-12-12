# Runtime Shell Architecture 3.6.0 Freeze Evidence

> **Domain**: runtime-shell
> **Version**: 3.6.0
> **Architecture state**: Architecture Frozen
> **Implementation status**: non-conformant
> **Rebase required**: false
> **Effective date**: 2026-12-12

## Authority

- Active root: `runtime-shell-3.6.0`
- Decision: `user-authorization:2026-12-12:runtime-shell-3.6.0-freeze`
- Decision background: `docs/rfc/RFC-019-运行壳-载荷的写法、发布时校验与大小上限（Draft）.md`, approved under `user-authorization:2026-12-11:rfc-019` (`2026-12-11T20:18:34+09:00`); `docs/rfc/RFC-020-运行壳-错误类别、各自答的状态和命令里的处置（Draft）.md`, approved under `user-authorization:2026-12-11:rfc-020` (`2026-12-11T20:18:34+09:00`). The freeze of the raw bytes in commit `5e6468e6e339b6ed94dd101644fcbba8593dcba5` was approved at `2026-12-12T10:05:53+09:00`.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-12:runtime-shell-3.6.0:architecture-committee` | `2026-12-12T10:05:53+09:00` |
| security | `user-authorization:2026-12-12:runtime-shell-3.6.0:security` | `2026-12-12T10:05:53+09:00` |
| sre | `user-authorization:2026-12-12:runtime-shell-3.6.0:sre` | `2026-12-12T10:05:53+09:00` |

## Immutable content

- Path: `docs/v3.6.0-运行壳架构设计蓝图.md`
- Raw SHA-256: `024fbaf3cca9cf86ac46ed5a4d8e8382c60983aef3c8afc07b7b6a328a19699e`
- Git blob: `e749653bede6b0098be2c9387018fe7bb36a1a89`
- Git commit: `5e6468e6e339b6ed94dd101644fcbba8593dcba5`

The commit contains the locked bytes at the registered path.

## State transition

- `runtime-shell-3.6.0`: CANDIDATE → ACTIVE, `effective=true`, `rebaseRequired=false`
- `runtime-shell-3.5.0`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v3.5.0-运行壳架构设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `0561c5c326a2e8de74403ff0132989d78c619f21285fb93dee9aa17fff4d1b83`
  - Git blob: `c058b8e3c4ba7c228d4da2e5b247b927bb56957b`
- Minor revision under runtime-shell 3.5.0 §12.2 (RFC-019, RFC-020). The compatibility epoch stays `1`. v3.6.0 adds §6.7 (payloads): MESSAGE-032 (the Runtime writes and reads a payload by one fixed set of rules that the JSON settings of a host or a plugin cannot change, and every transport delivers it as written), MESSAGE-033 (an integration event is checked against the schema its publisher declares before it is accepted, and every publication declares one; a command relies on the generated types checking at construction) and MESSAGE-034 (a payload takes at most 262,144 bytes, the same on every host and transport and not configurable); adds ERROR-018 (eight error categories, each with its meaning, HTTP status and the handling of a command) and ERROR-019 (a Capability's or a Handler's expected failure is answered by its category) in §4.6; adds four gates to appendix A; updates the specialized versions of §0.6, appendix A and appendix B (RFC-019 §3) and records the ruling in BRX-RS-GOVERNANCE-029. The rest of the text is v3.5.0.

Validator result at registration, with `--require-active --check-instructions --base-ref 5bc74ca224d96e66e83ac70478445583e2fd649f`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.6.0, identity-auth=1.1.2, frontend=1.2.4, multi-tenant=5.1.6, super-admin=5.0.2] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
