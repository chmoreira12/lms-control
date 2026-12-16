# Current state — 2026-12-16

## Checkpoint
Phases 01, 02 and initial phase 04 complete; canonical-origin correction accepted by all three CI pipelines. Phase 03/05 in progress: Academic Service foundation accepted, Identity Service and API Gateway foundations committed and expanded CI pending. No real manager session bridge, administrative API, Angular frontend, batch/audit services or authentication plugin yet. No connection to institutional Moodle.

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

Last implementation: e2a81f04b90c50856c3d393c7f6760fc6d922b5c. Verify main HEAD when resuming.

## Validation
- Infrastructure CI [run 49819231080](https://github.com/chmoreira12/lms-control/actions/runs/49819231080), commit c0f909b915c522362e0b0fb7c7600fc51f3099c9: completed success; all job steps verified, including PostgreSQL/Kafka start, topics, Moodle installation, repeated fixture seeding and authenticated sessions. Phase 02 accepted.
- Backend CI [run 49820703017](https://github.com/chmoreira12/lms-control/actions/runs/49820703017), commit 68b0fe635079bcfd73a45053fe891cd7d8ec5345: completed success; all job steps verified (Maven tests, actual PostgreSQL, JaCoCo, container build and readiness/denied route). Academic foundation accepted; phase 03 as a whole remains open.
- Infrastructure CI 49821565199 and Backend CI 49821817599 completed success. Moodle Integration CI 49821817701 completed failure: 9/9 contract tests and 3/3 host live tests passed; 0/3 container live tests passed (HTTP 303 / HTTP_FAILURE). Canonical origin mismatch is the diagnosed hypothesis; fix pending verification.
- Corrected Infrastructure CI 49823434854, Moodle Integration CI 49823434750 and Backend CI 49823395203 all completed success. Live log confirms 9+3+3 tests, no failures/errors/skips; fixtures and login smoke passed. Phase 04 initial read-only integration accepted; previous intermediate failures superseded.
- Expanded [Backend CI 49869267301](https://github.com/chmoreira12/lms-control/actions/runs/49869267301) on e2a81f04 was queued at checkpoint; earlier foundation commits triggered academic-only runs. No new Identity/Gateway test, dependency resolution or container pass claimed until final matrix/network job is green.
- Commands: see docs/deployment/academic-service.md and docs/deployment/local-infrastructure.md.

## Next action
1. Inspect main HEAD and Backend CI run 49869267301. Confirm academic/identity/gateway matrix jobs, Testcontainers, container builds, and application-network smoke all passed; repair failures in focused commits and record evidence.
2. Phase 05: evaluate supported target SSO (institutional mechanism unknown); for disposable lab, design a minimal Moodle-side session bridge, then implement capability-aware launch/short-lived single-use exchange with authenticated backchannel and session revocation. Threat-model browser state, redirect allowlist, expiry, logout and service authentication before enabling routes. Add schema/migrations only when session contract is defined. Do not reuse technical probe credentials or introduce mock login bypass.
3. Preserve deny-by-default resource services and Gateway, add protected error/OpenAPI contracts as endpoints are implemented; test manager/global/category restrictions and student denial. Phase 03 remains open for remaining foundations, phase 05 open for actual auth. No administrative calls before security validation.

## Open decisions/blockers
- Actual target Moodle version, SSO/authentication, permissions, plugin policy, API allowlist, custom fields/roles and identity matching unknown.
- Local Moodle 4.5.17 validated for lab only; PHP image minor tag is not digest-pinned. Validate patches, target version and deployment security before deployment. Cron not yet configured; fixture dates are relative to first seeding.
- Year filter and role counting semantics provisional. Hosting, privacy retention, service authentication, event schemas, staged input access and global Moodle request limit pending.
- Local Moodle canonical URL is now http://moodle.test:18080. Host users need a hosts entry; Docker uses the alias and same port. The revised routing passed live integration CI.
- Public repository: no internal data or deployment details; private visibility recommended before institutional-specific work.

## Continuity resources
Read AGENTS.md, docs/continuity/handoff.md, docs/continuity/milestone-history.md and docs/roadmap.md. Update checkpoint, roadmap and milestone history after significant implementation; do not conflate configuration with runtime evidence.
