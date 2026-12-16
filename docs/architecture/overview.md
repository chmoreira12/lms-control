# Architecture overview

## Proposed topology

Angular UI -> Spring Boot REST API -> Moodle integration adapter -> Moodle Web Services / optional local plugin.

Spring Boot -> PostgreSQL (audit, batch state, operational settings only).

Java 21, Spring Boot, Spring Security, Spring MVC/RestClient, JPA, Flyway, Angular/TypeScript/SCSS, Docker Compose, OpenAPI, JUnit/Mockito/WireMock/Testcontainers and GitHub Actions. Exact versions must be pinned during bootstrap after compatibility checks. Redis, Kafka and Kubernetes are optional later decisions.

## Monorepo
- backend/ — modular monolith.
- frontend/ — Angular administrative UI.
- moodle-plugin/local/lmscontrol/ — candidate minimal PHP integration.
- infrastructure/ — local containers and deployment manifests.
- docs/ — architecture, requirements, rules, integration, security, decisions and continuity.

Backend domains: authentication, user, course, category, enrollment, batch, dashboard, audit; integration.moodle and narrowly scoped shared utilities. Prefer domain boundaries and adapters over premature microservices.

Moodle remains authoritative. Avoid mirroring academic data in PostgreSQL. The adapter maps transport DTOs to application contracts, translates Moodle errors (including errors in HTTP 200 responses), and controls timeouts/retries. No direct DB access.

Deliver vertical slices (backend, frontend, tests, audit) by domain. Begin with an isolated local environment and a read-only integration smoke test before mutations. A mock API is useful for automated tests but cannot replace live compatibility testing.
