# Frontend Architecture 1.3.0 Freeze Evidence

> **Domain**: frontend
> **Version**: 1.3.0
> **Architecture state**: Architecture Frozen
> **Implementation status**: not-assessed
> **Rebase required**: false
> **Effective date**: 2027-01-02

## Authority

- Active root: `runtime-shell-3.8.0`
- Decision: `user-authorization:2027-01-02:frontend-1.3.0-freeze`
- Decision background: `docs/rfc/RFC-026-前端-只留MUI一个实现（Draft）.md`, approved under `user-authorization:2027-01-02:rfc-026` (`2027-01-02T08:49:27+09:00`). The release was approved with it; the text in commit `fa617d33a92ffc189bc7dccf410c7d2a48898714` has the approved words, put in by a script and compared piece by piece.
- Reviewer identity: `jsq`

Approvals:

| Role | Record | Approved at |
|---|---|---|
| architecture-committee | `user-authorization:2027-01-02:frontend-1.3.0:architecture-committee` | `2027-01-02T08:49:27+09:00` |
| security | `user-authorization:2027-01-02:frontend-1.3.0:security` | `2027-01-02T08:49:27+09:00` |
| sre | `user-authorization:2027-01-02:frontend-1.3.0:sre` | `2027-01-02T08:49:27+09:00` |

## Immutable content

- Path: `docs/v1.3.0-前端架构-设计蓝图.md`
- Raw SHA-256: `874d356d381963b2fc97d573f7db0bb9e15405e90872e42126af01a43206c0c9`
- Git blob: `8e32dcd579e8d7909e2dce9cbb24bce2311d2631`
- Git commit: `fa617d33a92ffc189bc7dccf410c7d2a48898714`

The commit contains the locked bytes at the registered path.

## State transition

- `frontend-1.3.0`: registered as ACTIVE, `effective=true`, `rebaseRequired=false`
- `frontend-1.2.7`: ACTIVE → SUPERSEDED, `effective=false`, moved to `docs/archived/v1.2.7-前端架构-设计蓝图.md`; its bytes are unchanged:
  - SHA-256: `fe77c0003219d6781d8c95906793b0ec302969922a567860cf3dadef3634ad88`
  - Git blob: `1caa746cc63d78870868c183c5b7ed5655c85e70`
- Minor revision (runtime-shell §12.2, RFC-026 §2): the parts of the pages have one implementation, `infra-adapter-ui-mui`; the blueprint names no second one. New rule `BRX-FE-UI-006`: every implementation of `UIAdapter` passes the one contract suite, a required check, before a console uses it. The overview names the adapters that are used (§1, §2, §3.1, §3.4, §3.5, §4, §7, appendix D). The inherited root stays 3.8.0. Compatibility epoch remains `1`. The contract `UIAdapter`, FE-1 to FE-13 and every other rule are unchanged; §9 records the changes. `rebaseRequired` stays `false`.

Validator result at registration, with `--require-active --check-instructions --base-ref 702fea5984f86d56e2ca4bfaee4fe90c283e3ccb`: `architecture-baseline: PASS: ACTIVE[runtime-shell=3.8.0, identity-auth=1.2.1, frontend=1.3.0, multi-tenant=6.1.0, super-admin=5.2.2] CANDIDATE(non-guiding)[none]`.

Architecture Frozen records an approved architecture authority. It does not assert implementation conformance, Implementation Accepted, or GA.
