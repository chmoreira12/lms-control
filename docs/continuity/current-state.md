# Current state — 2026-12-16

## Checkpoint
Phase 01 (planning) documented. No executable application, infrastructure configuration, plugin, or test suite yet. No connection to a real Moodle.

## Completed
- Initial README and v1 scope.
- Requirements, non-functional requirements, business rules, architecture, candidate Moodle services and security design.
- Roadmap, ADR-0001 and permanent agent instructions added with this checkpoint.

Last preceding planning commit: cd35b80a469f31bfac5cba607a9c2c0c989d9b42 (roadmap, ADR and initial handoff). Continuity protocol strengthened in the following documentation commit. Verify main HEAD when resuming. No implementation commits yet.

## Next action
Phase 02: select a supported Moodle release for an isolated local proof of concept, confirm official PHP/database requirements and reliable reproducible installation path, pin versions, then add Docker Compose and setup documentation. Keep Moodle DB and application DB separate; generate only synthetic accounts/courses/categories. Do not add Kafka or Kubernetes yet. Verify clean startup and local login when execution is available; report any unavailable execution.

## Validation
Documentation only. No builds, tests, runtime compatibility or production security verification performed. No commands to run yet.

## Open decisions/blockers
- Actual target Moodle version, SSO/authentication, permissions, plugin policy, API allowlist, custom fields/roles and identity matching unknown.
- Year filter and role counting semantics provisional.
- Hosting, privacy retention and operational limits not defined.
- Repository was created public; use generic documentation only, no internal data or deployment details. Private visibility is recommended before institutional-specific work.

## Continuity resources
Read AGENTS.md, docs/continuity/handoff.md, docs/continuity/milestone-history.md and docs/roadmap.md before continuing. Use docs/continuity/checkpoint-template.md after each significant implementation. The next phase remains 02; continuity documentation is not runtime progress.
