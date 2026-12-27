# Runtime Shell Architecture 3.7.0 Freeze Evidence

> **Domain**: runtime-shell
> **Version**: 3.7.0
> **Architecture state**: Architecture Frozen
> **Implementation status**: non-conformant
> **Rebase required**: false
> **Effective date**: 2026-12-27

## Authority

- Active root: `runtime-shell-3.7.0`
- Decision: `user-authorization:2026-12-27:runtime-shell-3.7.0-freeze`
- Decision background: `docs/rfc/RFC-021-运行壳-端点回答的写法、缺的成员与事务里的外部调用（Draft）.md`, approved under `user-authorization:2026-12-27:rfc-021` (`2026-12-27T07:29:42+09:00`). The freeze of the raw bytes in commit `d90edff0d3e4fb2e0886f509a3f5077e23d0adff` was approved at `2026-12-27T07:29:42+09:00`.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2026-12-27:runtime-shell-3.7.0:architecture-committee` | `2026-12-27T07:29:42+09:00` |
| security | `user-authorization:2026-12-27:runtime-shell-3.7.0:security` | `2026-12-27T07:29:42+09:00` |
| sre | `user-authorization:2026-12-27:runtime-shell-3.7.0:sre` | `2026-12-27T07:29:42+09:00` |

## Immutable content

- Path: `docs/v3.7.0-运行壳架构设计蓝图.md`
- Raw SHA-256: `239efe1e157fb519acc4edb88ba3aca355379c1b2a27db0eb78ea799d623caf5`
- Git blob: `10022949808550a5d78d170b15cf015cc755da8d`
- Git commit: `d90edff0d3e4fb2e0886f509a3f5077e23d0adff`

The commit contains the locked bytes at the registered path.

## State transition

- `runtime-shell-3.7.0`: registered as ACTIVE, `effective=true`, `rebaseRequired=false`
- `runtime-shell-3.6.0`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v3.6.0-运行壳架构设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `024fbaf3cca9cf86ac46ed5a4d8e8382c60983aef3c8afc07b7b6a328a19699e`
  - Git blob: `e749653bede6b0098be2c9387018fe7bb36a1a89`
- Minor revision under runtime-shell 3.6.0 §12.2 (RFC-021). The compatibility epoch stays `1`. v3.7.0 adds MANIFEST-034 (§5.4: the Runtime writes an endpoint's answer by the rules of a payload, and no JSON setting of a host or a plugin changes it) and DATA-048 (§7.3: no unit of work waits for a service outside Brix); extends item 4 of MESSAGE-032 (a member left out never reads as 0 or `false`); corrects CAP-011, item 1 of DATA-024 and the examples of §5.1 and §8.3; adds two gates to appendix A; updates the specialized versions of §0.6, appendix A and appendix B and records the ruling in BRX-RS-GOVERNANCE-030. The rest of the text is v3.6.0.

Validator result at registration, with `--require-active --check-instructions --base-ref 43b5a85637b2ef7c34a3dd9d760f91bb9cc06b45`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.7.0, identity-auth=1.1.3, frontend=1.2.5, multi-tenant=5.1.7, super-admin=5.0.3] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
