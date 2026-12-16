# Current state — 2026-12-16

## Checkpoint
Phases 01, 02 and initial phase 04 complete. Phase 03/05 in progress: Academic, Identity and Gateway foundations accepted by Backend CI; initial Moodle browser eligibility plugin validated; lab-only one-time grant issue/redeem and tests committed, live grant validation pending. No central manager session issuance, administrative API, Angular frontend or batch/audit services yet. No connection to institutional Moodle.

## Completed and committed
- Planning, four-service/Kafka architecture (ADR-0002), scope, rules, security, stack and draft contracts.
- 471b9ab867b2392d2ad77cd579fd11abe23a9a9e — four isolated service PostgreSQL databases.
- 6ce1f2efe179975b5cda3769255f0395b6d54e1c — Kafka KRaft and draft topics/DLTs.
- 4314961380b3a829db05979be51774b0d8ac506b — fix Compose topic variable interpolation via mounted script.
- b1b132a6a8066b5c56cc0b7fdd1c60a3a4a1a3b2 — local Moodle 4.5.17 source tag, PHP 8.3 image, dedicated PostgreSQL and private DB network, CLI installer.
- 945da414cf876756eee6f554ea628080772eba5d — synthetic fixtures through Moodle APIs.
- e39e1929edc098afa6082aaec0044acbf0c11e05 — correct manual enrollment role verification (unprotected role assignments), fixture profile and per-course counts.
- c0f909b915c522362e0b0fb7c7600fc51f3099c9 — Docker-capable CI and smoke tests for Kafka topics, repeated seeding and authenticated manager/student sessions.

- 326de46cfaf29c3e56352e185a146de33a516453 — Academic Service Spring Boot 4.0.10, Java 21, Maven, restrictive security, Actuator probes and HTTP tests.
- 6811ce0b8289c9567517346c9357ea78dd00fa89 — academic PostgreSQL, Flyway operation journal migration, JPA config and Testcontainers test.
- 8911edcfcdd3bfad31ca2a9e56ed93b3f0eb9ba2 — Academic Service Dockerfile and compose.apps.yaml.
- 68b0fe635079bcfd73a45053fe891cd7d8ec5345 — Backend CI Maven verification, JaCoCo artifact and container readiness smoke check.

- 998390b938c386fc05f7166b74eb9122757c7352 — lab-only restricted web service, non-admin probe and expiring token.
- 9a07bfafd666f80c700e83bcf104c7afc9c158a4 — Spring RestClient/JDK transport, sanitized failures, opt-in bean, contract tests.
- 3b587400786ec21a1067816150c0a5c81f4492ef — live Moodle tests from host/container, invalid token and allowlist checks, integration workflow.

- 2e14044aa9f4ef975cbfb85cadb4a3d5a1852b9c — canonical moodle.test:18080 origin, host DNS entry in CI, Compose alias, aligned PHP config, CLI guards and Java/test URLs.
- 88fa7a5582afeb215aac2df3e8c96fece69bccad — fix Apache Dockerfile syntax caused by replacement-string interpolation in previous commit; preserve history.

- 6c49ba39f803d2afaa32aa99f8f04fb2f16da52f — Identity Service bootstrap, owned PostgreSQL connection, health/security tests, container build; no session schema yet.
- 61999bb0a255fc078d282b30cd6ad0b6814a26b1 — reactive Spring Cloud Gateway 2025.1.2 BOM, explicit GET health routes, deny by default and routing/header-stripping tests.
- 7a3370de9a26641de9012b9f59e3297c4b27c8f9 — application Compose wiring for three services.
- e2a81f04b90c50856c3d393c7f6760fc6d922b5c — Backend CI matrix and full application network smoke.

- 050188322ae6164689586a423d693e9ec689cf9d — ADR-0003 session bridge design and local_lmscontrol capability eligibility endpoint.
- b99dd3c0a418e568f150b1b5b239cf08f633328a — named Docker plugin build context, real Moodle eligibility smoke tests and CI path coverage.

- c4b5b610ba9239411244b053b83ecd1cb9ec70fa — Moodle XMLDB grant schema/upgrade, S256 challenge, 60-second hashed grants, single-use lock, authenticated lab redemption and original-session/capability checks.
- 3f2eecc97066c415ea7d4dea5a6d5b17becfdfdb — optional Compose secret, disposable CI credentials and real grant security smoke scenarios.

Last implementation: 3f2eecc97066c415ea7d4dea5a6d5b17becfdfdb. Verify main HEAD when resuming.

## Validation
- Infrastructure CI [run 49819231080](https://github.com/chmoreira12/lms-control/actions/runs/49819231080), commit c0f909b915c522362e0b0fb7c7600fc51f3099c9: completed success; all job steps verified, including PostgreSQL/Kafka start, topics, Moodle installation, repeated fixture seeding and authenticated sessions. Phase 02 accepted.
- Backend CI [run 49820703017](https://github.com/chmoreira12/lms-control/actions/runs/49820703017), commit 68b0fe635079bcfd73a45053fe891cd7d8ec5345: completed success; all job steps verified (Maven tests, actual PostgreSQL, JaCoCo, container build and readiness/denied route). Academic foundation accepted; phase 03 as a whole remains open.
- Infrastructure CI 49821565199 and Backend CI 49821817599 completed success. Moodle Integration CI 49821817701 completed failure: 9/9 contract tests and 3/3 host live tests passed; 0/3 container live tests passed (HTTP 303 / HTTP_FAILURE). Canonical origin mismatch is the diagnosed hypothesis; fix pending verification.
- Corrected Infrastructure CI 49823434854, Moodle Integration CI 49823434750 and Backend CI 49823395203 all completed success. Live log confirms 9+3+3 tests, no failures/errors/skips; fixtures and login smoke passed. Phase 04 initial read-only integration accepted; previous intermediate failures superseded.
- Expanded [Backend CI 49869267301](https://github.com/chmoreira12/lms-control/actions/runs/49869267301) completed success on e2a81f04: Academic, Identity, Gateway matrix jobs and integrated application-network smoke all passed. Spring Cloud BOM and runtime verified. Intermediate run 49869159289 failed but is superseded by green matrix/network acceptance.
- Infrastructure CI 49871586441 and Moodle Integration CI 49871586408 completed success at b99dd3c; verified plugin installation, real eligibility scenarios and read-only host/container regression.
- New [Infrastructure CI 49873056973](https://github.com/chmoreira12/lms-control/actions/runs/49873056973) and [Moodle Integration CI 49873056840](https://github.com/chmoreira12/lms-control/actions/runs/49873056840) queued on 3f2eecc when checked. Intermediate runs 49872941214/49872941380 predate grant smoke wiring; use final runs. No grant pass claimed.
- Commands: see docs/deployment/academic-service.md and docs/deployment/local-infrastructure.md.

## Next action
1. Inspect HEAD and runs 49873056973/49873056840; verify new schema, grant scenarios including concurrent redemption/expiry/logout, and regressions. Fix failures by domain, record evidence. Test existing lab upgrade separately as fresh CI does not prove upgrade.
2. Read ADR-0003 and docs/security/moodle-grants.md. Implement Java Identity Service backchannel adapter and server-owned browser transaction (state and PKCE, exact callback/redirect and cookie binding); test against real Moodle. No central session or administrative route until live ongoing revalidation and browser binding are proven. Grant response currently has only actor/scope, not a central revocation handle. Moodle session_exists is simplified and does not invoke auth hooks; resolve target SSO semantics.
3. Add Java session migration, internal service authentication, CSRF, rotation, revocation and operation-specific permission tests in subsequent slices. Phase 03/05 still open. No institutional access.

## Open decisions/blockers
- Actual target Moodle version, SSO/authentication, permissions, plugin policy, API allowlist, custom fields/roles and identity matching unknown. Lab bridge design is provisional; administrator shortcut disabled for central eligibility, manager archetype receives capability by default; confirm target policy. Category eligibility currently scans contexts until a grant is found; profile scale before deployment. Lab grant endpoints disabled by default, HTTP local only; production TLS, privacy/cleanup, rotation and rate limiting pending.
- Local Moodle 4.5.17 validated for lab only; PHP image minor tag is not digest-pinned. Validate patches, target version and deployment security before deployment. Cron not yet configured; fixture dates are relative to first seeding.
- Year filter and role counting semantics provisional. Hosting, privacy retention, service authentication, event schemas, staged input access and global Moodle request limit pending.
- Local Moodle canonical URL is now http://moodle.test:18080. Host users need a hosts entry; Docker uses the alias and same port. The revised routing passed live integration CI.
- Public repository: no internal data or deployment details; private visibility recommended before institutional-specific work.

## Continuity resources
Read AGENTS.md, docs/continuity/handoff.md, docs/continuity/milestone-history.md and docs/roadmap.md. Update checkpoint, roadmap and milestone history after significant implementation; do not conflate configuration with runtime evidence.
