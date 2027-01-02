# Specialized Architecture Changelog

## 2027-01-02

### Frontend 1.3.0 Architecture Frozen

- Supersession target: `frontend-1.2.7`.
- Minor revision (runtime-shell §12.2, RFC-026 §2): the parts of the pages have one implementation, `infra-adapter-ui-mui`; the blueprint names no second one. New rule `BRX-FE-UI-006`: every implementation of `UIAdapter` passes the one contract suite, a required check, before a console uses it. The overview names the adapters that are used (§1, §2, §3.1, §3.4, §3.5, §4, §7, appendix D). The inherited root stays 3.8.0. Compatibility epoch remains `1`.
- The contract `UIAdapter`, FE-1 to FE-13 and every other rule are unchanged; §9 records the changes. `rebaseRequired` stays `false`.
- Decision background: RFC-026, approved under `user-authorization:2027-01-02:rfc-026`.
- Approved by architecture-committee, security, and sre under `user-authorization:2027-01-02:frontend-1.3.0-freeze`.
- Locked at commit `fa617d33a92ffc189bc7dccf410c7d2a48898714`, SHA-256 `874d356d381963b2fc97d573f7db0bb9e15405e90872e42126af01a43206c0c9`, Git blob `8e32dcd579e8d7909e2dce9cbb24bce2311d2631`, effective 2027-01-02.
- Registered as the unique ACTIVE frontend blueprint; frontend 1.2.7 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Super Admin 5.2.2 Architecture Frozen

- Supersession target: `super-admin-5.2.1`.
- Patch revision (runtime-shell §12.2, RFC-026 §2), one reference only: the table of §18 links the frontend blueprint 1.3.0. The inherited root stays 3.8.0. Compatibility epoch remains `4`.
- Rules, interfaces, permissions, audit actions and red lines are unchanged; §18.0i records the change. `rebaseRequired` stays `true`.
- Decision background: RFC-026, approved under `user-authorization:2027-01-02:rfc-026`.
- Approved by architecture-committee, security, and sre under `user-authorization:2027-01-02:super-admin-5.2.2-freeze`.
- Locked at commit `fa617d33a92ffc189bc7dccf410c7d2a48898714`, SHA-256 `514162cd98aeee32dc018715e08fbe866e0ceb3445a0fec19517c77dc901f0e3`, Git blob `44d397d099952fd25c7e8bfa5907425b5cbbe50a`, effective 2027-01-02.
- Registered as the unique ACTIVE super-admin blueprint; super-admin 5.2.1 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

## 2027-01-01

### Multi-Tenant 6.1.0 Architecture Frozen

- Supersession target: `multi-tenant-6.0.0`.
- Minor revision (runtime-shell §12.2, RFC-025 §2): the two registered cross-tenant accesses of the first owner's invitation (§6.4) hold for the invitations of later members, too; §5.7 and `BRX-TENANT-ENTRY-005` say how a later member accepts, through the one entry that both purposes share; §9.8.2 names the operations inside a tenant that need re-authentication (`BRX-IA-MFA-004`); §5.5 drops the column `token_verifier_version`, which was never built; §0.4 gets the acceptance item I12. The inherited root stays 3.8.0. Compatibility epoch remains `4`.
- T-1 to T-30, tokens, isolation, permission codes and their default grants are unchanged; appendix O records the changes. `rebaseRequired` stays `true`.
- Decision background: RFC-025, approved under `user-authorization:2027-01-01:rfc-025`.
- Approved by architecture-committee, security, and sre under `user-authorization:2027-01-01:multi-tenant-6.1.0-freeze`.
- Locked at commit `7f5072222c228b3cbff4850d63f10cf49a380d76`, SHA-256 `5ad978dae62591567e518d416ca549448620294cf5aa06e3a0357a1777882f5f`, Git blob `bc7ccc32436906f4b3b325144802fefc5efbc1f2`, effective 2027-01-01.
- Registered as the unique ACTIVE multi-tenant blueprint; multi-tenant 6.0.0 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Super Admin 5.2.1 Architecture Frozen

- Supersession target: `super-admin-5.2.0`.
- Patch revision (runtime-shell §12.2, RFC-024 §2), wording only: §3.2 no longer asks for `password_updated_at`, `failed_login_count` and `locked_until` in `sys_identity`, which belonged to the platform login with a password, and says that a later migration removes the two that exist; the `actorIdentityId` row of §5 says which operations record what: a reset and an operator's setup link the reason and how the person was confirmed, a revocation the reason. The inherited root stays 3.8.0. Compatibility epoch remains `4`.
- Rules, interfaces, permissions, audit actions and red lines are unchanged; §18.0h records the changes. `rebaseRequired` stays `true`.
- Decision background: RFC-024, approved under `user-authorization:2027-01-01:rfc-024`.
- Approved by architecture-committee, security, and sre under `user-authorization:2027-01-01:super-admin-5.2.1-freeze`.
- Locked at commit `fe45f880f251f4f5401b63ff7a6232f0f7f45ed5`, SHA-256 `7b42a78576841a26a948fae7d502c19db2e0b7099cbcb3265cfe50a2ca78e638`, Git blob `e604d227b18ee93b2b2614b67e792596ed205ab3`, effective 2027-01-01.
- Registered as the unique ACTIVE super-admin blueprint; super-admin 5.2.0 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

## 2026-12-30

### Identity Auth 1.2.1 Architecture Frozen

- Supersession target: `identity-auth-1.2.0`.
- Patch revision (runtime-shell §12.2, RFC-022 §3.1): `BRX-IA-MFA-004` names reading the payload of a message among the operations that need re-authentication, as super-admin `BRX-SA-AUTH-007` does; the inherited root moves from runtime-shell 3.7.0 to 3.8.0 (RFC-022 §6). Compatibility epoch remains `1`.
- The other rules and the red lines are unchanged; appendix H records the change. `rebaseRequired` stays `false`.
- Decision background: RFC-022, whose §6 is the release list of this batch, approved under `user-authorization:2026-12-29:rfc-022`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-30:identity-auth-1.2.1-freeze`.
- Locked at commit `9de6518c201774d8353af002ca64b8276bf5ce3d`, SHA-256 `06ee3b5ddf69a5be95738f762021fb6d4fdbebe051e71f99d710dc9f1db44c71`, Git blob `ddb5467929396e34026357cfbe0d6d6a3f65169f`, effective 2026-12-30.
- Registered as the unique ACTIVE identity-auth blueprint; identity-auth 1.2.0 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Frontend 1.2.7 Architecture Frozen

- Supersession target: `frontend-1.2.6`.
- Patch revision (runtime-shell §12.2): the inherited root moves from runtime-shell 3.7.0 to 3.8.0 (RFC-022 §6), because the validator requires every ACTIVE specialized blueprint to inherit the ACTIVE root; the identity-auth link of the head points at 1.2.1 (RFC-009 §3). Compatibility epoch remains `1`.
- Rules and red lines are unchanged; §9 records the change. `rebaseRequired` stays `false`.
- Decision background: RFC-022, whose §6 is the release list of this batch, approved under `user-authorization:2026-12-29:rfc-022`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-30:frontend-1.2.7-freeze`.
- Locked at commit `9de6518c201774d8353af002ca64b8276bf5ce3d`, SHA-256 `fe77c0003219d6781d8c95906793b0ec302969922a567860cf3dadef3634ad88`, Git blob `1caa746cc63d78870868c183c5b7ed5655c85e70`, effective 2026-12-30.
- Registered as the unique ACTIVE frontend blueprint; frontend 1.2.6 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Multi Tenant 6.0.0 Architecture Frozen

- Supersession target: `multi-tenant-5.1.8`.
- Major revision (runtime-shell §12.2, RFC-022 §4 and §8): red line T-3 is relaxed in one place. The platform reads messages through the message view of the Runtime, read-only, approved in the allowlist and recorded in the platform audit; §6.4 registers `platform-message-view`. RFC-022 §5 corrects old texts (error codes that were never used, refresh tokens that are random values, a capability that is deleted) and registers `effectivePermissions` in `BRX-TENANT-CONTRACT-007`; the inherited root moves from runtime-shell 3.7.0 to 3.8.0 (RFC-022 §6); the identity-auth link of the head points at 1.2.1 (RFC-009 §3). Compatibility epoch changes from `3` to `4`: nobody has to change anything, what was allowed stays allowed (RFC-022 §8 holds the migration plan and the notice period).
- DDL, the numbers T-1 to T-30, token claims, the permission catalog and default grants are unchanged; appendix N records the changes. `rebaseRequired` stays `true`.
- Decision background: RFC-022, whose §6 is the release list of this batch, approved under `user-authorization:2026-12-29:rfc-022`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-30:multi-tenant-6.0.0-freeze`.
- Locked at commit `9de6518c201774d8353af002ca64b8276bf5ce3d`, SHA-256 `2ec6fe4917c993b76c7b2ee9d7667b893845fc525e7e288c18314691f4ae1f14`, Git blob `90c82bb42e5b564885c600f806ad57c012d59355`, effective 2026-12-30.
- Registered as the unique ACTIVE multi-tenant blueprint; multi-tenant 5.1.8 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Super Admin 5.2.0 Architecture Frozen

- Supersession target: `super-admin-5.1.0`.
- Minor revision (runtime-shell §12.2, RFC-022 §3 and §5, RFC-014 §2): a read-only page for messages (`BRX-SA-OWNER-006`, two permissions, two audit actions, three endpoints); `BRX-SA-AUTH-008` makes `PermissionCode` the only source of the platform permission ids and §6 names two endpoints that were live already; the table of §2.1 loses its version column. The inherited root moves from runtime-shell 3.7.0 to 3.8.0 (RFC-022 §6); the identity-auth links point at 1.2.1 and the §18 frontend link at 1.2.7 (RFC-009 §3). Compatibility epoch remains `4`.
- Red lines are unchanged; §18.0g records the changes. `rebaseRequired` stays `true`.
- Decision background: RFC-022, whose §6 is the release list of this batch, and RFC-014, approved with it, approved under `user-authorization:2026-12-29:rfc-022`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-30:super-admin-5.2.0-freeze`.
- Locked at commit `9de6518c201774d8353af002ca64b8276bf5ce3d`, SHA-256 `d8d69132bd146f2f5008edfe2c614fc4c807d0ee1a85484a8dfcc10f12615f8e`, Git blob `74f5e9135db1760f542557d7dcc768102d3247ef`, effective 2026-12-30.
- Registered as the unique ACTIVE super-admin blueprint; super-admin 5.1.0 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

## 2026-12-28

### Identity Auth 1.2.0 Architecture Frozen

- Supersession target: `identity-auth-1.1.3`.
- Minor revision (runtime-shell §12.2, RFC-023 §2): platform administrators sign in and recover with passkeys only, without a password or TOTP; recovery codes, a reset by another administrator and an operator's setup link all send the one-time setup link to the registered mailbox. The inherited root stays 3.7.0. Compatibility epoch remains `1`.
- Red lines are unchanged; appendix G records the changes. `rebaseRequired` stays `false`.
- Decision background: RFC-023, whose §6 is the release list of this batch, approved under `user-authorization:2026-12-28:rfc-023`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-28:identity-auth-1.2.0-freeze`.
- Locked at commit `6f2bcb0890e5619faff1a572c49e837a78fa2bf6`, SHA-256 `7d83ef45d47f66832110cdca0915ed0ffe4c99f787b12578090a2e05ea7f3458`, Git blob `7790e35d3773df512fa490c18541b5a723c8c181`, effective 2026-12-28.
- Registered as the unique ACTIVE identity-auth blueprint; identity-auth 1.1.3 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Frontend 1.2.6 Architecture Frozen

- Supersession target: `frontend-1.2.5`.
- Patch revision (runtime-shell §12.2): the identity-auth link of the head points at 1.2.0 (RFC-009 §3, RFC-023 §6). The inherited root stays 3.7.0. Compatibility epoch remains `1`.
- Rules and red lines are unchanged; §9 records the change. `rebaseRequired` stays `false`.
- Decision background: RFC-023, whose §6 is the release list of this batch, approved under `user-authorization:2026-12-28:rfc-023`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-28:frontend-1.2.6-freeze`.
- Locked at commit `6f2bcb0890e5619faff1a572c49e837a78fa2bf6`, SHA-256 `9b1a508c30153bf783953f5f77169eee6e8f52714bdb436e8ffd4e5c66e6db39`, Git blob `f5c2a6e368a2c9c4db32a1e0c9ae46fe2040ecc6`, effective 2026-12-28.
- Registered as the unique ACTIVE frontend blueprint; frontend 1.2.5 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Multi Tenant 5.1.8 Architecture Frozen

- Supersession target: `multi-tenant-5.1.7`.
- Patch revision (runtime-shell §12.2): §6.1 registers two more global tables, `sys_platform_passkey` and `sys_platform_recovery_code` (RFC-023 §3.1); the identity-auth link of the head points at 1.2.0 (RFC-009 §3). The inherited root stays 3.7.0. Compatibility epoch remains `3`.
- DDL, red lines T-1 to T-30, token structure, the permission catalog and default grants, and the §6.4 cross-tenant register are unchanged; appendix M records the change. `rebaseRequired` stays `true`.
- Decision background: RFC-023, whose §6 is the release list of this batch, approved under `user-authorization:2026-12-28:rfc-023`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-28:multi-tenant-5.1.8-freeze`.
- Locked at commit `6f2bcb0890e5619faff1a572c49e837a78fa2bf6`, SHA-256 `004588acaabb7b1fa00f786f44cba60372d7c865d1375188ccfa4a5caccb82d8`, Git blob `8457826bf6928be9f3cb1c8371b6c7128c3c5061`, effective 2026-12-28.
- Registered as the unique ACTIVE multi-tenant blueprint; multi-tenant 5.1.7 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Super Admin 5.1.0 Architecture Frozen

- Supersession target: `super-admin-5.0.3`.
- Minor revision (runtime-shell §12.2, RFC-023 §3): platform administrators have no password and no TOTP; a reset ends the platform's credentials and sessions only; re-authentication (`BRX-SA-AUTH-007`) covers cross-tenant writes; two tables hold the passkeys and the hashes of the recovery codes. The identity-auth links point at 1.2.0 and the §18 frontend link at 1.2.6 (RFC-009 §3). The inherited root stays 3.7.0. Compatibility epoch remains `4`.
- Red lines are unchanged; §18.0f records the changes. RFC-014 comes with RFC-022. `rebaseRequired` stays `true`.
- Decision background: RFC-023, whose §6 is the release list of this batch, approved under `user-authorization:2026-12-28:rfc-023`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-28:super-admin-5.1.0-freeze`.
- Locked at commit `6f2bcb0890e5619faff1a572c49e837a78fa2bf6`, SHA-256 `d892d5f0e2d82b8a4b96e39d112a2d88c7f246279c0afd64d63de987065102dd`, Git blob `d9196399ee323aad013c3a1d3346dc07b263face`, effective 2026-12-28.
- Registered as the unique ACTIVE super-admin blueprint; super-admin 5.0.3 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

## 2026-12-27

### Identity Auth 1.1.3 Architecture Frozen

- Supersession target: `identity-auth-1.1.2`.
- Patch revision (runtime-shell §12.2): the inherited root moves from 3.6.0 to 3.7.0 (RFC-021 §3), because the validator requires every ACTIVE specialized blueprint to inherit the ACTIVE root. Compatibility epoch remains `1`.
- Rules and red lines are unchanged; appendix F records the change. `rebaseRequired` stays `false`.
- Decision background: RFC-021, whose §3 is the release list of this batch, approved under `user-authorization:2026-12-27:rfc-021`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-27:identity-auth-1.1.3-freeze`.
- Locked at commit `d90edff0d3e4fb2e0886f509a3f5077e23d0adff`, SHA-256 `96b9d5c2b7cd260aaa4a1d2bab2072b3ef6fc4692844fc4f93c2371ea88b7154`, Git blob `ae96e0526bab9f3913012de86d8927a5df31a56f`, effective 2026-12-27.
- Registered as the unique ACTIVE identity-auth blueprint; identity-auth 1.1.2 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Frontend 1.2.5 Architecture Frozen

- Supersession target: `frontend-1.2.4`.
- Patch revision (runtime-shell §12.2): the inherited root moves from 3.6.0 to 3.7.0 (RFC-021 §3), because the validator requires every ACTIVE specialized blueprint to inherit the ACTIVE root; the identity-auth link of the head points at 1.1.3 (RFC-009 §3). Compatibility epoch remains `1`.
- Rules and red lines are unchanged; §9 records the change. `rebaseRequired` stays `false`.
- Decision background: RFC-021, whose §3 is the release list of this batch, approved under `user-authorization:2026-12-27:rfc-021`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-27:frontend-1.2.5-freeze`.
- Locked at commit `d90edff0d3e4fb2e0886f509a3f5077e23d0adff`, SHA-256 `3ecfc33fc905c8ce4a029092f42d1097bc2f5cc2ffbe51b4502fbe1bc8add9c4`, Git blob `1c2dd0436976bcd89656f0f41a9ef60de01f8c22`, effective 2026-12-27.
- Registered as the unique ACTIVE frontend blueprint; frontend 1.2.4 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Multi Tenant 5.1.7 Architecture Frozen

- Supersession target: `multi-tenant-5.1.6`.
- Patch revision (runtime-shell §12.2): the inherited root moves from 3.6.0 to 3.7.0 (RFC-021 §3), because the validator requires every ACTIVE specialized blueprint to inherit the ACTIVE root; the identity-auth link of the head points at 1.1.3 (RFC-009 §3). Compatibility epoch remains `3`.
- DDL, red lines T-1 to T-30, token structure, the permission catalog and default grants, and the §6.4 cross-tenant register are unchanged; appendix L records the change. `rebaseRequired` stays `true`.
- Decision background: RFC-021, whose §3 is the release list of this batch, approved under `user-authorization:2026-12-27:rfc-021`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-27:multi-tenant-5.1.7-freeze`.
- Locked at commit `d90edff0d3e4fb2e0886f509a3f5077e23d0adff`, SHA-256 `521cb4885c10ecc073a7f3a248e829f95a0f01ce544e696319cba9daf3b50f48`, Git blob `8c1f8d54d0957c171fe96f0a33bff96d60c28885`, effective 2026-12-27.
- Registered as the unique ACTIVE multi-tenant blueprint; multi-tenant 5.1.6 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Super Admin 5.0.3 Architecture Frozen

- Supersession target: `super-admin-5.0.2`.
- Patch revision (runtime-shell §12.2): the inherited root moves from 3.6.0 to 3.7.0 (RFC-021 §3), because the validator requires every ACTIVE specialized blueprint to inherit the ACTIVE root; the identity-auth links of the head and the §18 table point at 1.1.3 and the §18 frontend link at 1.2.5 (RFC-009 §3). Compatibility epoch remains `4`.
- Rules and red lines are unchanged; §18.0e records the change. RFC-014 still waits for the next super-admin version with a content change (D205). `rebaseRequired` stays `true`.
- Decision background: RFC-021, whose §3 is the release list of this batch, approved under `user-authorization:2026-12-27:rfc-021`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-27:super-admin-5.0.3-freeze`.
- Locked at commit `d90edff0d3e4fb2e0886f509a3f5077e23d0adff`, SHA-256 `0116a453268116feb6b868ece15e9b6647545ebbc4142dc48182aee461d91d26`, Git blob `db1aa2b75a27f55607bdcf294ac80c11d4507784`, effective 2026-12-27.
- Registered as the unique ACTIVE super-admin blueprint; super-admin 5.0.2 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

## 2026-12-12

### Identity Auth 1.1.2 Architecture Frozen

- Supersession target: `identity-auth-1.1.1`.
- Patch revision (runtime-shell §12.2): the inherited root moves from 3.5.0 to 3.6.0 (RFC-019 §3), because the validator requires every ACTIVE specialized blueprint to inherit the ACTIVE root. Compatibility epoch remains `1`.
- Rules and red lines are unchanged; appendix E records the change. `rebaseRequired` stays `false`.
- Decision background: RFC-019, whose §3 is the release list of this batch, approved under `user-authorization:2026-12-11:rfc-019`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-12:identity-auth-1.1.2-freeze`.
- Locked at commit `5e6468e6e339b6ed94dd101644fcbba8593dcba5`, SHA-256 `b1aa59fffedb76c8f81d10c5de6c3206cd2b0011c5441f521ff80f734ff1bd9d`, Git blob `0ec11feb43502f647b72e3fe10441974458d9c38`, effective 2026-12-12.
- Registered as the unique ACTIVE identity-auth blueprint; identity-auth 1.1.1 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Frontend 1.2.4 Architecture Frozen

- Supersession target: `frontend-1.2.3`.
- Patch revision (runtime-shell §12.2): the inherited root moves from 3.5.0 to 3.6.0 (RFC-019 §3), for the same reason; the identity-auth link of the head points at 1.1.2 (RFC-009 §3). Compatibility epoch remains `1`.
- Rules and red lines are unchanged; §9 records the change. `rebaseRequired` stays `false`.
- Decision background: RFC-019, approved under `user-authorization:2026-12-11:rfc-019`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-12:frontend-1.2.4-freeze`.
- Locked at commit `5e6468e6e339b6ed94dd101644fcbba8593dcba5`, SHA-256 `a554e6840a61149eb7291277ca23c1fb56c94a3480bdb212e0d41f5b180e1ea4`, Git blob `bf842bb47b6e924f0f40a0f5d544b12ad3930d61`, effective 2026-12-12.
- Registered as the unique ACTIVE frontend blueprint; frontend 1.2.3 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Super Admin 5.0.2 Architecture Frozen

- Supersession target: `super-admin-5.0.1`.
- Patch revision (runtime-shell §12.2): the inherited root moves from 3.5.0 to 3.6.0 (RFC-019 §3), for the same reason; the identity-auth links of the head and the §18 table point at 1.1.2 and the §18 frontend link at 1.2.4 (RFC-009 §3). Compatibility epoch remains `4`.
- Rules and red lines are unchanged; §18.0d records the change. RFC-014 still waits for the next super-admin version with a content change (D205).
- Keeps `rebaseRequired=true` because the persistence review required since runtime-shell 3.1.0 is not complete.
- Decision background: RFC-019, approved under `user-authorization:2026-12-11:rfc-019`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-12:super-admin-5.0.2-freeze`.
- Locked at commit `5e6468e6e339b6ed94dd101644fcbba8593dcba5`, SHA-256 `7e6279e9f3ba0ca0835129b46816aae39321d58ec20cb817d5d1941d18a547ac`, Git blob `09bb23753a38dbe2284878c724bf8de97d317a48`, effective 2026-12-12.
- Registered as the unique ACTIVE super-admin blueprint; super-admin 5.0.1 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Multi Tenant 5.1.6 Architecture Frozen

- Supersession target: `multi-tenant-5.1.5`.
- Patch revision (runtime-shell §12.2): the inherited root moves from 3.5.0 to 3.6.0 (RFC-019 §3), for the same reason; the identity-auth link of the head points at 1.1.2 (RFC-009 §3). Compatibility epoch remains `3`.
- DDL, red lines T-1 to T-30, token structure, the permission catalog and default grants, and the §6.4 cross-tenant register are unchanged; appendix K records the change.
- Keeps `rebaseRequired=true` because the §7 review required since runtime-shell 3.1.0 is not complete.
- Decision background: RFC-019, approved under `user-authorization:2026-12-11:rfc-019`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-12:multi-tenant-5.1.6-freeze`.
- Locked at commit `5e6468e6e339b6ed94dd101644fcbba8593dcba5`, SHA-256 `9220f6367c67a330df44dcc0057664ede8a80efa9facbf6e1f8229e0baa8e777`, Git blob `178a703c1d860af9ab2750191bfb5af000e12eaf`, effective 2026-12-12.
- Registered as the unique ACTIVE multi-tenant blueprint; multi-tenant 5.1.5 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

## 2026-12-06

### Identity Auth 1.1.1 Architecture Frozen

- Supersession target: `identity-auth-1.1.0`.
- Patch revision (runtime-shell §12.2): the inherited root moves from 3.4.0 to 3.5.0 (RFC-016 §4), because the validator requires every ACTIVE specialized blueprint to inherit the ACTIVE root. Compatibility epoch remains `1`.
- Rules and red lines are unchanged; appendix D records the change. `rebaseRequired` stays `false`.
- Decision background: RFC-016, whose §4 is the release list of this batch, approved under `user-authorization:2026-12-06:rfc-016`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-06:identity-auth-1.1.1-freeze`.
- Locked at commit `babe9e886603d315049f6a0b551ffd5ad4530136`, SHA-256 `bc339aab1c9ce25a9abb9323818b0620fd41fde9bc0e2495992724b1ff26ab7c`, Git blob `eef2efe1b57781b7de2698546484938114b653c2`, effective 2026-12-06.
- Registered as the unique ACTIVE identity-auth blueprint; identity-auth 1.1.0 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Frontend 1.2.3 Architecture Frozen

- Supersession target: `frontend-1.2.2`.
- Patch revision (runtime-shell §12.2): the inherited root moves from 3.4.0 to 3.5.0 (RFC-016 §4), for the same reason; the identity-auth link of the head points at 1.1.1 (RFC-009 §3). Compatibility epoch remains `1`.
- Rules and red lines are unchanged; §9 records the change. `rebaseRequired` stays `false`.
- Decision background: RFC-016, approved under `user-authorization:2026-12-06:rfc-016`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-06:frontend-1.2.3-freeze`.
- Locked at commit `babe9e886603d315049f6a0b551ffd5ad4530136`, SHA-256 `7225bcb1e1abb852c8b344d0c326dc359b80967d8116564d7e27c6b921253237`, Git blob `7dd74bea5bcfb23e31170f9666ec8ff9925f4a5e`, effective 2026-12-06.
- Registered as the unique ACTIVE frontend blueprint; frontend 1.2.2 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Super Admin 5.0.1 Architecture Frozen

- Supersession target: `super-admin-5.0.0`.
- Patch revision (runtime-shell §12.2): the inherited root moves from 3.4.0 to 3.5.0 (RFC-016 §4), for the same reason; the identity-auth links of the head and the §18 table point at 1.1.1 and the §18 frontend link at 1.2.3 (RFC-009 §3). Compatibility epoch remains `4`.
- Rules and red lines are unchanged; §18.0c records the change. RFC-014 still waits for the next super-admin version with a content change (D205).
- Keeps `rebaseRequired=true` because the persistence review required since runtime-shell 3.1.0 is not complete.
- Decision background: RFC-016, approved under `user-authorization:2026-12-06:rfc-016`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-06:super-admin-5.0.1-freeze`.
- Locked at commit `babe9e886603d315049f6a0b551ffd5ad4530136`, SHA-256 `1bfcdf0738e05b5515a6b7b02e738c60b7a25930c36a6bea4057bd409765f43b`, Git blob `267ae34559c6bfe6166514fa7a4e4cf5215c04a4`, effective 2026-12-06.
- Registered as the unique ACTIVE super-admin blueprint; super-admin 5.0.0 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Multi Tenant 5.1.5 Architecture Frozen

- Supersession target: `multi-tenant-5.1.4`.
- Patch revision (runtime-shell §12.2): the inherited root moves from 3.4.0 to 3.5.0 (RFC-016 §4), for the same reason; the identity-auth link of the head points at 1.1.1 (RFC-009 §3). Compatibility epoch remains `3`.
- DDL, red lines T-1 to T-30, token structure, the permission catalog and default grants, and the §6.4 cross-tenant register are unchanged; appendix J records the change.
- Keeps `rebaseRequired=true` because the §7 review required since runtime-shell 3.1.0 is not complete.
- Decision background: RFC-016, approved under `user-authorization:2026-12-06:rfc-016`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-12-06:multi-tenant-5.1.5-freeze`.
- Locked at commit `babe9e886603d315049f6a0b551ffd5ad4530136`, SHA-256 `65bd9dbbc75f9343a0c23f4028b5b780b8018c975f609f73d439cd0363291c5e`, Git blob `ae9feab02e3fd87be225156db05e42d1f2abd521`, effective 2026-12-06.
- Registered as the unique ACTIVE multi-tenant blueprint; multi-tenant 5.1.4 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

## 2026-11-14

### Identity Auth 1.1.0 Architecture Frozen

- Supersession target: `identity-auth-1.0.1`.
- Minor revision (runtime-shell §12.2): inherits runtime-shell 3.4.0 (RFC-009 §3); adds `BRX-IA-ONBOARD-004` (the platform Bootstrap session opens on the identity protocol surface and its token stays in the server-side BFF session) and `BootstrapSessionCapability` in the §2 L2A contracts (RFC-013 §3); the §0.2 table names sibling blueprints without versions (RFC-009 §3 addendum). Compatibility epoch remains `1`.
- Appendix C records the change. `rebaseRequired` stays `false`.
- Decision background: RFC-013 and RFC-009, approved under `user-authorization:2026-11-13:rfc-013` and `user-authorization:2026-11-13:rfc-009`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-11-14:identity-auth-1.1.0-freeze`.
- Locked at commit `5cd72d6d04d426dca1f916e59c908b0601642a2c`, SHA-256 `dd2d1cd16d9ec264d8c0e36b856032bec57942e4eb570df040272d50bb6e79c1`, Git blob `4c3a76e9c4382bc6687ddf9f48088e598c998d90`, effective 2026-11-14.
- Registered as the unique ACTIVE identity-auth blueprint; identity-auth 1.0.1 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Frontend 1.2.2 Architecture Frozen

- Supersession target: `frontend-1.2.1`.
- Patch revision (runtime-shell §12.2): inherits runtime-shell 3.4.0 and fixes two stale references: the identity-auth link points at 1.1.0, and appendix A no longer lists four documents that no longer exist (RFC-009 §3). Compatibility epoch remains `1`.
- Rules and red lines are unchanged; §9 records the change. `rebaseRequired` stays `false`.
- Decision background: RFC-009, approved under `user-authorization:2026-11-13:rfc-009`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-11-14:frontend-1.2.2-freeze`.
- Locked at commit `5cd72d6d04d426dca1f916e59c908b0601642a2c`, SHA-256 `1145bb59c65c3f0c7959cc948ae735180d3c692171e699caaa86a4b77874decf`, Git blob `cfd2dcd7f361d34a99b2919c49e48d57d0e7d730`, effective 2026-11-14.
- Registered as the unique ACTIVE frontend blueprint; frontend 1.2.1 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Super Admin 5.0.0 Architecture Frozen

- Supersession target: `super-admin-4.0.1`.
- Major revision (runtime-shell §12.2, GOVERNANCE-008): the Bootstrap session moves to the BFF (RFC-013 §2). The §6 table drops `POST /api/platform/bootstrap/session`; the note under it, the §9 BootstrapOnlyGuard row, the §9 frontend red line and UI-002 say the BFF holds the session. Compatibility epoch moves from `3` to `4`. The migration plan is RFC-013 §4 and §6; the notice period ran from the RFC-013 draft on main (2026-11-09) to this release (RFC-013 §5, D128).
- The same version inherits runtime-shell 3.4.0, refers to root ERROR-017 in NOTIFY-003, the end of §15.4 and the §18 notification row (RFC-012 §3), states D95 in BOOT-004 and fixes ten dead links (RFC-009 §3). §18.0b records the change.
- Keeps `rebaseRequired=true` because the persistence review required since runtime-shell 3.1.0 is not complete.
- Until queue item 2 is built, the code still opens the Bootstrap session under `/api`; EX-2026-005 now also names UI-002 and identity-auth ONBOARD-004 (D129).
- Decision background: RFC-013, RFC-012 and RFC-009, approved under `user-authorization:2026-11-13:rfc-013`, `user-authorization:2026-11-13:rfc-012` and `user-authorization:2026-11-13:rfc-009`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-11-14:super-admin-5.0.0-freeze`.
- Locked at commit `5cd72d6d04d426dca1f916e59c908b0601642a2c`, SHA-256 `a91c9a23ae008ad5b19f6ec6999edd8a9af99019ba17e3dca7e678a85a7b651c`, Git blob `a86526e1d376e5aa305fe7905b49b04d9546b137`, effective 2026-11-14.
- Registered as the unique ACTIVE super-admin blueprint; super-admin 4.0.1 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

### Multi Tenant 5.1.4 Architecture Frozen

- Supersession target: `multi-tenant-5.1.3`.
- Patch revision (runtime-shell §12.2): `platform-admin` reads and writes tenant data through the internal contract `brix.internal.tenant.administration`, never a typed Query (RFC-011 §3 and its addendum: §6.3 item 4, the §11.2 TenantUsageQuery row, CONTRACT-005, §11.5 item 2, T-3 whose gate is the descriptor schema plus an access-policy test, the §18 and §0.2 rows). It inherits runtime-shell 3.4.0, fixes stale references and names sibling blueprints without versions (RFC-009 §3 and its addendum). Compatibility epoch remains `3`.
- DDL, tokens, the permission catalog, the T-1 to T-30 numbering and §6.4 are unchanged; §0.0e and appendix I record the change.
- Keeps `rebaseRequired=true` because the §7 review required since runtime-shell 3.1.0 is not complete.
- Decision background: RFC-011 and RFC-009, approved under `user-authorization:2026-11-13:rfc-011` and `user-authorization:2026-11-13:rfc-009`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-11-14:multi-tenant-5.1.4-freeze`.
- Locked at commit `5cd72d6d04d426dca1f916e59c908b0601642a2c`, SHA-256 `47296495aa55e31d0e36ab2288c80c8ad6d21d11e43fc20226f3ba9934437932`, Git blob `638c8acb283fc673d64dde18d6e536c5e4c828e1`, effective 2026-11-14.
- Registered as the unique ACTIVE multi-tenant blueprint; multi-tenant 5.1.3 is SUPERSEDED, moved into `docs/archived/` and remains byte-for-byte unchanged.

## 2026-10-28

These four entries were recorded on 2026-11-05. The freeze left them out, so they are written from the lock, the freeze evidence and the text differences between versions.

### Identity Auth 1.0.1 Architecture Frozen

- Supersession target: `identity-auth-1.0`.
- Patch revision (runtime-shell §12.2): the inherited root moves from 3.2.0 to 3.3.0, because the validator requires every ACTIVE specialized blueprint to inherit the ACTIVE root. Compatibility epoch remains `1`.
- Rules and red lines are unchanged; appendix B records the change. `rebaseRequired` stays `false`.
- Decision background: RFC-008, approved under `user-authorization:2026-10-28:rfc-008`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-10-28:identity-auth-1.0.1-freeze`.
- Locked at commit `00b2f8fa9c019cd6a487bc8480998876b305e91a`, SHA-256 `2ee48f3c7eb1ffd208b2c1faf638f97aac8c9675e941f299505c37d9cff21632`, Git blob `4052b0acdfd893d7ea5829453e9ec66d173587a2`, effective 2026-10-28.
- Registered as the unique ACTIVE identity-auth blueprint; identity-auth 1.0 is SUPERSEDED and remains byte-for-byte unchanged.

### Frontend 1.2.1 Architecture Frozen

- Supersession target: `frontend-1.2`.
- Patch revision (runtime-shell §12.2): the inherited root moves from 3.2.0 to 3.3.0, for the same reason. Compatibility epoch remains `1`.
- Rules are unchanged. `rebaseRequired` stays `false`.
- Decision background: RFC-008, approved under `user-authorization:2026-10-28:rfc-008`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-10-28:frontend-1.2.1-freeze`.
- Locked at commit `00b2f8fa9c019cd6a487bc8480998876b305e91a`, SHA-256 `c5ffd5390d765e017ac14c4020fe4234fe22fe8e97644ca4f55c1be99ed96fac`, Git blob `71d0de056cb78e6999f856c3588133e6f654e7e3`, effective 2026-10-28.
- Registered as the unique ACTIVE frontend blueprint; frontend 1.2 is SUPERSEDED and remains byte-for-byte unchanged.

### Super Admin 4.0.1 Architecture Frozen

- Supersession target: `super-admin-4.0`.
- Patch revision (runtime-shell §12.2): the inherited root moves from 3.2.0 to 3.3.0, for the same reason. Compatibility epoch remains `3`.
- Rules and red lines are unchanged; §18.0a records the change. It also notes that the next rebase review writes the RFC-008 §4 reading into the text: the §1.3a red line binds `platform-admin` audit writes and does not exclude the custodial writes registered under root DATA-045 and DATA-047.
- Keeps `rebaseRequired=true` because the persistence review required since runtime-shell 3.1.0 is not complete.
- Decision background: RFC-008, approved under `user-authorization:2026-10-28:rfc-008`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-10-28:super-admin-4.0.1-freeze`.
- Locked at commit `00b2f8fa9c019cd6a487bc8480998876b305e91a`, SHA-256 `a2cd70e7580ec822ecb1c0bb912b0b52dfed044eba37527a999688be99f39689`, Git blob `0ac2a98b5dfcc0deb3a5e43ad121ed6d94be5439`, effective 2026-10-28.
- Registered as the unique ACTIVE super-admin blueprint; super-admin 4.0 is SUPERSEDED and remains byte-for-byte unchanged.

### Multi Tenant 5.1.3 Architecture Frozen

- Supersession target: `multi-tenant-5.1.2`.
- Patch revision (runtime-shell §12.2): the inherited root moves from 3.2.0 to 3.3.0, for the same reason. Compatibility epoch remains `3`.
- DDL, red lines T-1 to T-30, token structure, the permission catalog and default grants, and the §6.4 cross-tenant register are unchanged; appendix H records the change.
- Keeps `rebaseRequired=true` because the persistence review required since runtime-shell 3.1.0 is not complete.
- Decision background: RFC-008, approved under `user-authorization:2026-10-28:rfc-008`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-10-28:multi-tenant-5.1.3-freeze`.
- Locked at commit `00b2f8fa9c019cd6a487bc8480998876b305e91a`, SHA-256 `573d7101d8d176897a2d6289a401685427bf6ae1bf2e30474319e8c356f2d99a`, Git blob `14ec1b0e4ddea8ba644e98e244597e47d8681065`, effective 2026-10-28.
- Registered as the unique ACTIVE multi-tenant blueprint; multi-tenant 5.1.2 is SUPERSEDED and remains byte-for-byte unchanged.

## 2026-10-27

### Multi Tenant 5.1.2 Architecture Frozen

- Supersession target: `multi-tenant-5.1.1`.
- Patch revision (runtime-shell 3.2.0 §12.2: a correction that does not change observable contracts or red lines); compatibility epoch remains `3`.
- §6.1 adds `sys_setup_token` and `sys_bootstrap_state`, the two global tables super-admin 4.0 defines. It is now also the persistence adapter's global-table register: a table without `tenant_id` that is not listed fails startup.
- New §6.4 registers every allowed cross-tenant access and forbids the rest:
  - login-time Actor discovery;
  - FIRST_OWNER invitation resolution by token;
  - the invitation resend after an invitee completes setup;
  - platform-targeted operations.
- §6 states that `TenantInterceptor` means the adapter's ORM-level tenant filter (root `BRX-RS-DATA-040`).
- DDL, red lines T-1 to T-30, token structure, the permission catalog and default grants are unchanged.
- Keeps `rebaseRequired=true` because the persistence review required since runtime-shell 3.1.0 is not complete.
- Decision background: RFC-005, ruled under `user-authorization:2026-10-27:rfc-005-ruling` (option A for the resend).
- Approved by architecture-committee, security, and sre under `user-authorization:2026-10-27:multi-tenant-5.1.2-freeze`.
- Locked at commit `3aaf4c4ed374e8f6cc2b586051cadbcc359d0c07`, SHA-256 `fb0b9f26704f76afc8bad41433bcd51831b28872bedeb692aad3a164a356cceb`, Git blob `e35b88fe3894f4d973a31b07abb0a099365281c6`, effective 2026-10-27.
- Registered as the unique ACTIVE multi-tenant blueprint; multi-tenant 5.1.1 is SUPERSEDED and remains byte-for-byte unchanged.

### Multi Tenant 5.1.1 Architecture Frozen

- Supersession target: `multi-tenant-5.1`.
- Patch revision (runtime-shell 3.2.0 §12.2: a correction that does not change observable contracts or red lines); compatibility epoch remains `3`.
- Resolves the 5.1 conflict on who sends tenant member invitations: §5.5 and §5.7 now agree with §9.8.2. ACTIVE members holding `tenant:member:invite` (by default OWNER and ADMIN) send `TENANT_MEMBER` invitations; an invitation whose target role is OWNER appoints an OWNER, so creating, resending or revoking it also needs `tenant:owner:transfer` (`BRX-TENANT-AUTHZ-007`), and an ADMIN invites only ADMIN or MEMBER.
- The permission catalog and default grants, DDL, red lines T-1 to T-30, token structure and isolation semantics are unchanged.
- Keeps `rebaseRequired=true` because the persistence review required since runtime-shell 3.1.0 is not complete.
- Decision background: RFC-004, ruled under `user-authorization:2026-10-27:rfc-004-ruling` (option A).
- Approved by architecture-committee, security, and sre under `user-authorization:2026-10-27:multi-tenant-5.1.1-freeze`.
- Locked at commit `668d66f97be6527409f6971fb649c4530f5064e8`, SHA-256 `a36e48707a0797c6c7210208b779f7c02896c8a8e5b000d8fbfde4e0f42d094a`, Git blob `e6bbdfaffcabb41a05425c1508f6973431f3a825`, effective 2026-10-27.
- Registered as the unique ACTIVE multi-tenant blueprint; multi-tenant 5.1 is SUPERSEDED and remains byte-for-byte unchanged.

## 2026-10-23

### Multi Tenant 5.1 Architecture Frozen

- Supersession target: `multi-tenant-5.0`.
- Compatibility epoch remains `3`: adds tenant authorization without changing member, principal, token structure, DDL or isolation semantics.
- Adds §9.8 tenant minimal RBAC (`BRX-TENANT-AUTHZ-001` to `012`): permission codes only from plugin manifests; built-in Actor (OWNER, ADMIN, MEMBER) and Subject (CUSTOMER, GUEST) roles; default grants declared next to each permission; an immutable grant table built at H3/B2; request-time expansion of `mtype`/`ptype` with no trusted permission list in tokens; `TENANT`/`SELF` data scopes delivered to handlers in the access decision (`BRX-TENANT-CONTRACT-007`); Subject roles limited to `SELF`; tenant endpoints accept either actor or subject tokens (`tenant-actor` / `tenant-subject`); tenant console permission catalog for `platform-tenant`.
- Adds red lines T-29 and T-30; T-11 and T-22 keep their meaning and gain startup gates; adds implementation item I11.
- Keeps `rebaseRequired=true` because the persistence review required since runtime-shell 3.1.0 is not complete.
- Decision background: RFC-003, ruled under `user-authorization:2026-10-23:rfc-003-ruling`.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-10-23:multi-tenant-5.1-freeze`.
- Locked at commit `3d726a0eeb7ac1bee8bcfa98680f3ff0356ad8ce`, SHA-256 `5bd94f07d37f5e51c1fec03daf1e08ceecca818edad9cdb8cee0c6c1f5bd8179`, Git blob `1c6f40dd722b6858298b0206348795e8fdf8fa2c`, effective 2026-10-23.
- Registered as the unique ACTIVE multi-tenant blueprint; multi-tenant 5.0 is SUPERSEDED and remains byte-for-byte unchanged.

## 2026-10-22

### Identity Auth 1.0 Architecture Frozen

- New specialized domain `identity-auth`; no supersession target. Decision background: RFC-002.
- Becomes the single specialized SSoT for how platform administrators, tenant staff and end users authenticate: three client classes, hosted login with identifier-first flow, credentials (password, passkey, TOTP, recovery codes, SMS/email codes, third-party login layer with Google first), assurance levels `brix:aal1` / `brix:aal2` / `brix:aal2-phr`, trusted devices, layered sessions, onboarding, recovery, abuse controls and authentication audit; red lines IA-1 to IA-7.
- All tenant staff must use two factors; platform administrators must use phishing-resistant authenticators on every authentication.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-10-22:identity-auth-1.0-freeze`.
- Locked at commit `289fe504f511bca2cb3d92038b1eff77c3dd4d1e`, SHA-256 `0908c3731126891b9ede15a58f50e1fbf56de4e0fec61971256561b2384a866a`, Git blob `d1e6eb33c4398593c2485731eb81b160be47b25a`, effective 2026-10-22.
- Registered as the unique ACTIVE identity-auth blueprint; `requiredActiveDomains` now includes `identity-auth`.

### Super Admin 4.0 Architecture Frozen

- Supersession target: `super-admin-3.0`.
- Compatibility epoch changes from `2` to `3`: platform login moves to the identity protocol surface as the `platform-console` client; the `/api/platform/auth/login`, `/login/totp`, `/setup/*` and `/api/platform/admins/me/change-password` Runtime Entries are removed.
- Platform authentication requires `brix:aal2-phr` (passkey or hardware security key); TOTP is recovery only; setup registers a passkey and recovery codes; Platform Token claims use `acr`/`amr`/`auth_time`/`sid`; adds `BRX-SA-AUTH-007` step-up, `BRX-SA-SEC-013`, `BRX-SA-SEC-014` and red line SA-13.
- Keeps `rebaseRequired=true` because the persistence review required since runtime-shell 3.1.0 is not complete.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-10-22:super-admin-4.0-freeze`.
- Locked at commit `289fe504f511bca2cb3d92038b1eff77c3dd4d1e`, SHA-256 `7e38ea714f414b71f8b2ebf792322e4f1215a62cb80b70bad43bd3f816f74777`, Git blob `6ed11b6e1002a1975a5bf80077537e2428920a2c`, effective 2026-10-22.
- Registered as the unique ACTIVE super-admin blueprint; super-admin 3.0 is SUPERSEDED and remains byte-for-byte unchanged.

### Multi Tenant 5.0 Architecture Frozen

- Supersession target: `multi-tenant-4.0`.
- Compatibility epoch changes from `2` to `3`: tenant staff and end users log in through the `tenant-console` and brand-app clients of the identity protocol surface; `/api/auth/login/actor` and `/api/auth/login/subject` are no longer public APIs.
- Login-time discovery, one-time selection tickets and stable `contextId` semantics are preserved and executed inside the authentication service; context switching and refresh go through the BFF; adds §9.7 staff MFA policy (`BRX-TENANT-AUTH-001`, `BRX-TENANT-AUTH-002`) and implementation item I10.
- Keeps `rebaseRequired=true` because the persistence review required since runtime-shell 3.1.0 is not complete.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-10-22:multi-tenant-5.0-freeze`.
- Locked at commit `289fe504f511bca2cb3d92038b1eff77c3dd4d1e`, SHA-256 `90a5cf442221cd5bca4bd92d26342c1df9fa0900b028e68997bd55de247b8d4f`, Git blob `a003f3736afbf40f98bca96ebcc2b8a4d89ba004`, effective 2026-10-22.
- Registered as the unique ACTIVE multi-tenant blueprint; multi-tenant 4.0 is SUPERSEDED and remains byte-for-byte unchanged.

### Frontend 1.2 Architecture Frozen

- Supersession target: `frontend-1.1`.
- Compatibility epoch remains `1`.
- Adds §2.3a: session state only from the BFF, no Access/Refresh Token in the browser, unified step-up and session-expiry redirects, hosted login pages with strict CSP and no third-party scripts, no credential pages in consoles (`BRX-FE-AUTH-002` to `005`); adds red line FE-13; completes the confirmation review for runtime-shell 3.1.0.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-10-22:frontend-1.2-freeze`.
- Locked at commit `289fe504f511bca2cb3d92038b1eff77c3dd4d1e`, SHA-256 `bff96b4ba558320fd23e5d6b1aed74618a81c534493e8da559043f070916ec91`, Git blob `001843ca587b5b209811f8d54261946cae91903f`, effective 2026-10-22.
- Registered as the unique ACTIVE frontend blueprint; frontend 1.1 is SUPERSEDED and remains byte-for-byte unchanged.

## 2026-07-27

### Frontend 1.1 Architecture Frozen

- Supersession target: `frontend-1.0`.
- Compatibility epoch remains `1` because the public layering direction is retained and tightened.
- Uses the complete frontend 1.0 document as its detailed base and retains the UIAdapter inventory, Design Tokens model, migration guide, component mapping, naming map, FAQ, and industry comparison.
- Replaces the outdated sections with the single Runtime Shell, Page → Hook/ViewModel → Repository → Http/Query Capability, BrixUI/useUI, explicit Route/Guard security domains, no-referrer security-link handling, frontend-owned FE redlines, and evidence-bound acceptance matrix.
- Removes direct Runtime registration and release-time workspace-link examples; Host composition and frontend BOM now own provider selection and version alignment.
- Reclassifies the former v1.0 green implementation matrix as evidence requiring revalidation rather than inherited architecture acceptance.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-07-27:frontend-1.1-freeze`.
- Locked at commit `55c6e13d42d60bd09a481c6cbee2c0a57f878de1`, SHA-256 `1ba8246c70bb4417cc6b826ca76bcea369b7f6f11a868b65ba0a2599c4d900c2`, effective 2026-07-27.
- Registered as the unique ACTIVE frontend blueprint; frontend 1.0 is SUPERSEDED and remains byte-for-byte unchanged.

### Super Admin 3.0 Architecture Frozen

- Supersession target: `super-admin-2.0`.
- Compatibility epoch changes from `1` to `2` because the L2C/Spring business path is removed.
- Rebuilt from the complete 926-line super-admin 2.0 blueprint rather than retaining the former concise candidate; detailed data model, permissions, endpoint inventory, flows, UI, security, implementation order, acceptance matrix and appendices were retained and rebased as an integrated 3.0 document.
- Reclassifies `platform-admin` as L2B `platform-operational`, requires descriptor/ServiceLoader discovery, and routes all Data Owner access through four frozen `OperationalContext` internal contracts.
- Removes startup Runner/listener business writes and the database Bootstrap user; Stage A now begins only after B3 and uses a SecretCapability/security-profile code to obtain a short-lived, one-time `BOOTSTRAP_SETUP` session.
- Removes the dev-only setup URL response, common bypass permission, fixed password/hash/TTL/lockout parameters, direct Notification/Repository/Service access, and private event publication.
- Adds platform tenant creation and FIRST_OWNER invitation lifecycle while preserving tenant Owner transactions, canonical Event/Outbox semantics, and the rule that a platform administrator never becomes a tenant member.
- Updates frontend coverage to Page → Hook → Repository → HttpCapability with BrixUI/useUI, isolated Platform/Actor/Subject/Bootstrap guards, no-referrer handling, and complete loading/error/empty/validation states.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-07-27:super-admin-3.0-freeze`.
- Locked at commit `5eb15aad06607ca6d5f44a7b0f920e4d399ff0e7`, SHA-256 `22d677432aa456cee3de372389ecff306b8718127ad9c3f0a175c208a75baaf6`, Git blob `a88d703389c11dc146ec95d1756175eb336537e1`, effective 2026-07-27.
- Registered as the unique ACTIVE super-admin blueprint; super-admin 2.0 is SUPERSEDED and its historical bytes remain unchanged.

### Multi Tenant 4.0 Architecture Frozen

- Supersession target: `multi-tenant-3.1.3`.
- Compatibility epoch changes from `1` to `2` because unregistered platform Capabilities and the private event envelope are removed.
- Rebuilt from the complete 1,392-line v3.1.3 base into a 1,463-line integrated blueprint; preserves detailed DDL, Actor/Subject token flows, context selection, isolation, FIRST_OWNER concurrency, roadmap and terminology rather than retaining the former summary-only Candidate.
- Freezes OSS `platform-tenant` as the sole Data Owner for the platform tenant directory, retains only Catalog-registered `TenantContextCapability`, replaces directory/quota/config/business-object platform Capabilities with typed Plugin contracts, and adopts the root canonical Event Envelope and Outbox/Inbox/Relay semantics.
- Freezes `platform-admin OperationalContext -> brix.internal.tenant.administration -> platform-tenant local transaction`, Runtime Entry/Manifest/ServiceLoader boundaries, monotonic Flyway governance, frontend 1.1 Page/Hook/Repository/HttpCapability rules, and explicit audit/Timeline ownership.
- Approved by architecture-committee, security, and sre under `user-authorization:2026-07-27:multi-tenant-4.0-freeze`.
- Locked at commit `2eff43cde17797eb34f5e99e17f55ef5b7126dad`, SHA-256 `70a68b4fde9825dc810df392dbca16aa87d019e99e3561ac12f3333214f84439`, Git blob `7021d98d7c28fb7560385facc48d83f1dd7f67bf`, effective 2026-07-27.
- Registered as the unique ACTIVE multi-tenant blueprint; multi-tenant 3.1.3 is SUPERSEDED and remains byte-for-byte unchanged.

### Notification Plan 3.2.1 Draft

- Supersession target after review: the frozen v3.2.0 implementation plan.
- Moves notification orchestration behind `platform-admin → OperationalContext → internal contract → Data Owner local transaction`.
- Classifies `platform-notification` as the L2B Capability policy/provider and SMTP as the L2C Adapter.
- Adds the FIRST_OWNER template resources required by the Bootstrap flow and removes reliance on unregistered `TenantConfigCapability`.

The remaining candidates and drafts listed above are not ACTIVE architecture authorities or implementation acceptance records. Architecture Frozen records still require separate implementation evidence before `Implementation Accepted / GA`.
