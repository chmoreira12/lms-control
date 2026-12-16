# Roadmap

Status legend: [x] completed planning deliverable; [ ] pending. Each step requires documented acceptance evidence.

- [x] 01 — Project planning: scope, requirements, owner-approved microservices/Kafka architecture, stack alignment, business rules, integration/security proposal, roadmap and handoff.
- [x] 02 — Isolated environment: select and pin supported Moodle/PHP/database versions, Docker Compose, Moodle database, isolated service PostgreSQL databases, Kafka KRaft with explicit topics when needed, synthetic seed data, setup guide. Progress: Compose with four service DBs, Kafka and Moodle DB/web, local installation/fixture scripts and CI smoke checks committed. Runtime validation passed: [Infrastructure CI](https://github.com/chmoreira12/lms-control/actions/runs/49819231080). Acceptance: clean boot and local Moodle login; no real environment access.
- [ ] 03 — Backend foundation: Java 21, Maven, compatible Spring Boot dependencies, independent services and Gateway, config, owned JPA/Flyway migrations, error format, OpenAPI, CI; bootstrap incrementally. Progress: Academic Service foundation, persistence, health/security, container and backend workflow committed; foundation CI accepted (run 49820703017). Identity Service and API Gateway foundations and three-service network CI passed (49869267301). Batch/audit services, common error contract and OpenAPI pending. Acceptance: build and test pipeline pass.
- [x] 04 — Integration: Academic service Moodle client, read-only site-info smoke test, API contract checks, DTOs, timeouts and error mapping, HTTP contract tests; live local verification. Initial read-only site-info adapter, isolated HTTP server tests, restricted token provisioning and live CI committed; canonical-origin fix verified by Moodle Integration CI 49823434750: 9 contract, 3 host and 3 container tests passed. Initial integration acceptance complete; further domain-specific Moodle functions remain to be implemented in their slices. WireMock remains an option for more complex scenarios.
- [ ] 05 — Auth/security: identity service and Gateway, evaluate existing SSO vs local plugin, resource-service authorization, service authentication, actor context, session expiry/logout/revocation and negative tests. Progress: Identity/Gateway foundations validated; ADR-0003 lab session bridge proposal, Moodle capability-based browser eligibility and live negative checks committed; CI pending. One-time code, secure exchange, central sessions, live revalidation and operation-specific actor authorization remain pending.
- [ ] 06 — Categories: list/tree, create/edit, movement and authorization; first integrated Angular slice.
- [ ] 07 — Courses: search/filter/pagination, create/edit/duplicate, dates/status, participant counts and permissions; UI and audit.
- [ ] 08 — Users: search, create, edit, suspend/reactivate where permitted, inspect enrollments; UI and audit.
- [ ] 09 — Enrollment: existing/new user workflows, assignable roles, partial failure and reconciliation; UI and audit.
- [ ] 10 — Batch: CSV/XLSX preview, limits, validation, batch service, Kafka commands/outcomes, outbox/inbox, durable jobs, progress, per-row outcome, reconciliation, DLT, safe retry, global Moodle limits and permission revalidation.
- [ ] 11 — Frontend consolidation: navigation, dashboard, complete domain screens, responsive and accessible states. Frontend slices start earlier.
- [ ] 12 — Audit and observability: audit service, durable event consumption, completeness, metrics, logs, retention, health, distributed tracing and failure scenarios; instrumentation and audit begin with first mutation. Add Prometheus/Grafana, Jenkins and SonarQube.
- [ ] 13 — Homologation: compatibility, security/load tests, container and local Kubernetes validation, deployment/rollback documentation and authorized staging acceptance.

## Decisions pending
Target Moodle version, authentication mechanism, plugin installation policy, enabled services, custom roles/fields and identifiers, year filter, timezone, role count semantics, hosting and retention. Spring Cloud compatibility, message schemas, internal service authentication, staged input access and distributed Moodle request limit also require validation. Resolve local choices before environment bootstrap; resolve institution-specific choices before any deployment.

No advanced reports in v1.
