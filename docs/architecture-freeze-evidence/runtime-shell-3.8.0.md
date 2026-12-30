# Runtime Shell Architecture 3.8.0 Freeze Evidence

> **Domain**: runtime-shell
> **Version**: 3.8.0
> **Architecture state**: Architecture Frozen
> **Implementation status**: non-conformant
> **Rebase required**: false
> **Effective date**: 2026-12-30

## Authority

- Active root: `runtime-shell-3.8.0`
- Decision: `user-authorization:2026-12-30:runtime-shell-3.8.0-freeze`
- Decision background: `docs/rfc/RFC-022-运行壳-平台控制台看消息（Draft）.md`, approved under `user-authorization:2026-12-29:rfc-022` (`2026-12-29T07:30:07+09:00`). The release of this batch was approved at `2026-12-30T21:17:00+09:00`; the texts in commit `9de6518c201774d8353af002ca64b8276bf5ce3d` are the approved sentences, put in by a script and compared sentence by sentence.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-30:runtime-shell-3.8.0:architecture-committee` | `2026-12-30T21:17:00+09:00` |
| security | `user-authorization:2026-12-30:runtime-shell-3.8.0:security` | `2026-12-30T21:17:00+09:00` |
| sre | `user-authorization:2026-12-30:runtime-shell-3.8.0:sre` | `2026-12-30T21:17:00+09:00` |

## Immutable content

- Path: `docs/v3.8.0-运行壳架构设计蓝图.md`
- Raw SHA-256: `67757b226734f1be9b59c3d254f8759c7fdc768e6970c62cbdd3318e21dd4eb5`
- Git blob: `9bed19199088bbacc984d90b3ca7d842664a5225`
- Git commit: `9de6518c201774d8353af002ca64b8276bf5ce3d`

The commit contains the locked bytes at the registered path.

## State transition

- `runtime-shell-3.8.0`: registered as ACTIVE, `effective=true`, `rebaseRequired=false`
- `runtime-shell-3.7.0`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v3.7.0-运行壳架构设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `239efe1e157fb519acc4edb88ba3aca355379c1b2a27db0eb78ea799d623caf5`
  - Git blob: `10022949808550a5d78d170b15cf015cc755da8d`
- Minor revision under runtime-shell 3.7.0 §12.2 (RFC-022 §2). The compatibility epoch stays `1`. v3.8.0 adds HOST-025 (§8.1: the read-only operational view of the Runtime may carry a view of the messages, a privilege of its own; an overview without payload and without `partitionKey`, and the payload of one message, masked by its data classification; no replay, discard or resend; every read is audited first), adds half a sentence to LAYER-016, adds the gate `operational-message-view-test` to appendix A, updates the specialized versions of §0.6, appendix A and appendix B and records the ruling in BRX-RS-GOVERNANCE-031. The rest of the text is v3.7.0.
- The gate `operational-message-view-test` comes with the code (message page, point 3). Until it passes, the HOST group stays `missing-blocking` (GOVERNANCE-012); no exemption is registered (RFC-022 §7).

Validator result at registration, with `--require-active --check-instructions --base-ref 52c5e52efe744e8137323415f699faeb226df5e3`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.8.0, identity-auth=1.2.1, frontend=1.2.7, multi-tenant=6.0.0, super-admin=5.2.0] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
