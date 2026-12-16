# Current state — 2026-12-16

## Checkpoint
Phases 01 and 02 complete; phase 02 runtime acceptance passed. Phase 03 in progress: first Java Academic Service foundation committed, backend CI pending. No Moodle API client, Angular frontend, other Java services or authentication plugin yet. No connection to institutional Moodle.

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

Last implementation: 68b0fe635079bcfd73a45053fe891cd7d8ec5345. Verify main HEAD when resuming.

## Validation
- Infrastructure CI [run 49819231080](https://github.com/chmoreira12/lms-control/actions/runs/49819231080), commit c0f909b915c522362e0b0fb7c7600fc51f3099c9: completed success; all job steps verified, including PostgreSQL/Kafka start, topics, Moodle installation, repeated fixture seeding and authenticated sessions. Phase 02 accepted.
- Backend CI [run 49820703017](https://github.com/chmoreira12/lms-control/actions/runs/49820703017), commit 68b0fe635079bcfd73a45053fe891cd7d8ec5345: queued when checked. No Java build/test/container pass claimed yet. Java 21 available locally, Maven/Docker/Podman unavailable; CI is the validation runner.
- Commands: see docs/deployment/academic-service.md and docs/deployment/local-infrastructure.md.

## Next action
1. Inspect Backend CI run 49820703017 and latest HEAD; correct any failures in focused commits and record verified results.
2. Continue phase 03 incrementally: standardize problem details/error handling when API endpoints are added, verify springdoc 3.x compatibility and add OpenAPI under secure access; select compatible Spring Cloud release train before Gateway.
3. Start phase 04 Academic Moodle integration vertical slice after the Academic foundation is green: narrowly scoped lab web service setup, HTTP client, read-only site-info proof, error/timeout contract tests and live integration. Do not expose academic operations until phase 05 security is implemented. Bootstrap remaining services with their relevant slices; do not mark phase 03 complete merely from one service.
 
## Open decisions/blockers
- Actual target Moodle version, SSO/authentication, permissions, plugin policy, API allowlist, custom fields/roles and identity matching unknown.
- Local Moodle 4.5.17 validated for lab only; PHP image minor tag is not digest-pinned. Validate patches, target version and deployment security before deployment. Cron not yet configured; fixture dates are relative to first seeding.
- Year filter and role counting semantics provisional. Hosting, privacy retention, service authentication, event schemas, staged input access and global Moodle request limit pending.
- Local Moodle canonical URL is http://localhost:18080; service-container routing must be explicitly tested in phase 04.
- Public repository: no internal data or deployment details; private visibility recommended before institutional-specific work.

## Continuity resources
Read AGENTS.md, docs/continuity/handoff.md, docs/continuity/milestone-history.md and docs/roadmap.md. Update checkpoint, roadmap and milestone history after significant implementation; do not conflate configuration with runtime evidence.
