# Current state — 2026-12-16

## Checkpoint
Phase 01 (planning) documented. No executable application, infrastructure configuration, plugin, or test suite yet. No connection to a real Moodle.

## Completed
- Initial README and v1 scope.
- Requirements, non-functional requirements, business rules, architecture, candidate Moodle services and security design.
- Roadmap and permanent agent instructions, followed by owner-approved microservices/Kafka direction (ADR-0002 supersedes ADR-0001), four-service topology, stack alignment and draft event contracts.

Last preceding planning commit: c8679b19bb1347322a3751710b3760c816ddcb2c (continuity protocol). Architecture revision follows. Verify main HEAD when resuming. No implementation commits yet.

## Next action
Phase 02: select a supported Moodle release for an isolated local proof of concept, confirm official PHP/database requirements and reliable reproducible installation path, pin versions, then add Docker Compose and setup documentation. Use separate Moodle DB and service-owned PostgreSQL databases, synthetic accounts/courses/categories; add Kafka KRaft to local baseline in a bounded step, with isolated ports/volumes. Kubernetes is a later milestone. Confirm pinned versions and Spring Cloud compatibility before service bootstrap. Verify clean startup and local login when execution is available; report any unavailable execution.

## Validation
Documentation only. No builds, tests, runtime compatibility or production security verification performed. No commands to run yet.

## Open decisions/blockers
- Actual target Moodle version, SSO/authentication, permissions, plugin policy, API allowlist, custom fields/roles and identity matching unknown.
- Year filter and role counting semantics provisional.
- Hosting, privacy retention and operational limits not defined; Spring Cloud compatibility, actor delegation, event schemas, staged data access, and Moodle-wide concurrency controls require validation.
- Repository was created public; use generic documentation only, no internal data or deployment details. Private visibility is recommended before institutional-specific work.

## Continuity resources
Read AGENTS.md, docs/continuity/handoff.md, docs/continuity/milestone-history.md and docs/roadmap.md before continuing. Use docs/continuity/checkpoint-template.md after each significant implementation. The next phase remains 02; architecture and continuity documentation are not runtime progress.
