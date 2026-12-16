# Roadmap

Status legend: [x] completed planning deliverable; [ ] pending. Each step requires documented acceptance evidence.

- [x] 01 — Project planning: scope, requirements, architecture, business rules, integration candidates, security proposal, roadmap and handoff.
- [ ] 02 — Isolated environment: select and pin supported Moodle/PHP/database versions, Docker Compose, Moodle database and separate application PostgreSQL, synthetic seed data, setup guide. Acceptance: clean boot and local Moodle login; no real environment access.
- [ ] 03 — Backend foundation: Java 21, Maven, compatible Spring Boot dependencies, module structure, config, JPA/Flyway, error format, OpenAPI, CI. Acceptance: build and test pipeline pass.
- [ ] 04 — Integration: Moodle client, read-only site-info smoke test, API contract checks, DTOs, timeouts and error mapping, WireMock tests; live local verification.
- [ ] 05 — Auth/security: evaluate existing SSO vs local plugin, threat model, context-aware authorization, session expiry/logout/revocation and negative tests.
- [ ] 06 — Categories: list/tree, create/edit, movement and authorization; first integrated Angular slice.
- [ ] 07 — Courses: search/filter/pagination, create/edit/duplicate, dates/status, participant counts and permissions; UI and audit.
- [ ] 08 — Users: search, create, edit, suspend/reactivate where permitted, inspect enrollments; UI and audit.
- [ ] 09 — Enrollment: existing/new user workflows, assignable roles, partial failure and reconciliation; UI and audit.
- [ ] 10 — Batch: CSV/XLSX preview, limits, validation, asynchronous durable jobs, progress, per-row outcome, safe retry and permission revalidation. Evaluate Kafka only if justified.
- [ ] 11 — Frontend consolidation: navigation, dashboard, complete domain screens, responsive and accessible states. Frontend slices start earlier.
- [ ] 12 — Audit and observability: completeness, metrics, logs, retention, health and operational failure scenarios; instrumentation begins with first mutation.
- [ ] 13 — Homologation: compatibility, security/load tests, deployment/rollback documentation and authorized staging acceptance.

## Decisions pending
Target Moodle version, authentication mechanism, plugin installation policy, enabled services, custom roles/fields and identifiers, year filter, timezone, role count semantics, hosting and retention. Resolve local choices before environment bootstrap; resolve institution-specific choices before any deployment.

No advanced reports in v1.
