# Current state — 2026-12-16

## Checkpoint
Phase 01 complete (planning); phase 02 implemented as configuration/scripts, pending runtime acceptance. No Java/Angular services or authentication plugin yet. No connection to institutional Moodle.

## Completed and committed
- Planning, four-service/Kafka architecture (ADR-0002), scope, rules, security, stack and draft contracts.
- 471b9ab867b2392d2ad77cd579fd11abe23a9a9e — four isolated service PostgreSQL databases.
- 6ce1f2efe179975b5cda3769255f0395b6d54e1c — Kafka KRaft and draft topics/DLTs.
- 4314961380b3a829db05979be51774b0d8ac506b — fix Compose topic variable interpolation via mounted script.
- b1b132a6a8066b5c56cc0b7fdd1c60a3a4a1a3b2 — local Moodle 4.5.17 source tag, PHP 8.3 image, dedicated PostgreSQL and private DB network, CLI installer.
- 945da414cf876756eee6f554ea628080772eba5d — synthetic fixtures through Moodle APIs.
- e39e1929edc098afa6082aaec0044acbf0c11e05 — correct manual enrollment role verification (unprotected role assignments), fixture profile and per-course counts.
- c0f909b915c522362e0b0fb7c7600fc51f3099c9 — Docker-capable CI and smoke tests for Kafka topics, repeated seeding and authenticated manager/student sessions.

Last implementation: c0f909b915c522362e0b0fb7c7600fc51f3099c9. Verify main HEAD when resuming.

## Validation
GitHub commits confirmed. Docker/Podman unavailable in authoring environment. Official Moodle 4.5 server requirements and v4.5.17 tag/CLI and manual enrollment source inspected; runtime compatibility not proven. Infrastructure CI added; query for last implementation SHA returned no workflow runs at checkpoint. No successful build, startup, fixture creation, login or CI run observed. See docs/deployment/local-infrastructure.md for commands. Phase 02 remains unchecked.

## Next action
1. Inspect Infrastructure CI runs at current HEAD; if none, use Actions > Infrastructure CI > Run workflow (workflow_dispatch) or local Docker runner. Do not presume a push via Git API starts a run.
2. Review CI logs and fix any install/fixture/login/Kafka failures in focused commits; confirm all smoke checks pass. Record actual evidence before marking phase 02 complete.
3. Then bootstrap academic-service as the first Java 21/Spring Boot service, following stack baseline and separate Maven build; validate versions including Spring Cloud before Gateway. Keep security restrictions and no production access. Other services follow incrementally.

## Open decisions/blockers
- Actual target Moodle version, SSO/authentication, permissions, plugin policy, API allowlist, custom fields/roles and identity matching unknown.
- Local Moodle 4.5.17 chosen for lab only; PHP image minor tag is not digest-pinned. Validate patches, target version and container runtime before deployment. Cron not yet configured; fixture dates are relative to first seeding.
- Year filter and role counting semantics provisional. Hosting, privacy retention, service authentication, event schemas, staged input access and global Moodle request limit pending.
- Local Moodle canonical URL is http://localhost:18080; service-container routing must be explicitly tested in phase 04.
- Public repository: no internal data or deployment details; private visibility recommended before institutional-specific work.

## Continuity resources
Read AGENTS.md, docs/continuity/handoff.md, docs/continuity/milestone-history.md and docs/roadmap.md. Update checkpoint, roadmap and milestone history after significant implementation; do not conflate configuration with runtime evidence.
