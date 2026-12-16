# Current state — 2026-12-16

## Checkpoint
Phase 01 documented; phase 02 in progress. Service PostgreSQL and Kafka Compose configuration committed but unverified at runtime. No executable application, Moodle installation, plugin or test suite yet. No connection to a real Moodle.

## Completed
- Initial README and v1 scope.
- Requirements, non-functional requirements, business rules, architecture, candidate Moodle services and security design.
- Roadmap and permanent agent instructions, followed by owner-approved microservices/Kafka direction (ADR-0002 supersedes ADR-0001), four-service topology, stack alignment and draft event contracts.

Infrastructure implementation commits:
- 471b9ab867b2392d2ad77cd579fd11abe23a9a9e — isolated PostgreSQL databases, .env.example and .gitignore.
- 6ce1f2efe179975b5cda3769255f0395b6d54e1c — Kafka KRaft and explicit draft topics/DLTs.

Last implementation: 6ce1f2efe179975b5cda3769255f0395b6d54e1c. Verify main HEAD when resuming.

## Next action
Continue phase 02: select a supported Moodle release, verify official PHP/database requirements, pin versions and add isolated Moodle and its own database to Compose. Add synthetic fixtures, setup instructions and CI smoke checks. Validate compose configuration, database readiness, Kafka topics and clean Moodle boot/login on a Docker-capable runner. Kubernetes is a later milestone. Confirm Spring Cloud compatibility before service bootstrap.

## Validation
GitHub commits confirmed; Docker and Podman executables unavailable in the authoring environment. No Compose config validation, container startup, health checks or integration tests run. See docs/deployment/local-infrastructure.md for setup and validation commands; do not mark phase 02 complete until evidence exists.

## Open decisions/blockers
- Actual target Moodle version, SSO/authentication, permissions, plugin policy, API allowlist, custom fields/roles and identity matching unknown.
- Year filter and role counting semantics provisional.
- Hosting, privacy retention and operational limits not defined; Spring Cloud compatibility, actor delegation, event schemas, staged data access, and Moodle-wide concurrency controls require validation.
- Repository was created public; use generic documentation only, no internal data or deployment details. Private visibility is recommended before institutional-specific work.

## Continuity resources
Read AGENTS.md, docs/continuity/handoff.md, docs/continuity/milestone-history.md and docs/roadmap.md before continuing. Use docs/continuity/checkpoint-template.md after each significant implementation. Phase 02 remains in progress; the committed infrastructure configuration is not evidence of successful runtime startup.
