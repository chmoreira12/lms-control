# Technology baseline

Align with the Payment Engine repository as inspected on 2026-12-16 (reference commit 0d47796ad7196c71415864f9fe419ac491916c12). These are baseline pins, not claims of latest versions, support or tested compatibility in LMS Control. Verify dependency resolution, security patches and compatibility at bootstrap, documenting any deviation.

| Technology | Baseline |
|---|---|
| Java / build | Java 21 / Maven |
| Spring Boot | 4.0.10 reference |
| Spring MVC, Security, Data JPA/Hibernate, Kafka, Actuator | Boot-managed versions |
| Spring Cloud Gateway | Spring Cloud 2025.1.2 BOM, Gateway Server WebFlux; validated in Backend CI 49869267301 |
| PostgreSQL | 17.6 reference for service DBs; Moodle DB independently selected |
| Kafka | apache/kafka:4.0.0 reference, KRaft |
| Flyway | Boot-managed plus PostgreSQL module |
| Angular / TypeScript / RxJS | 21.2.0 / 5.9.3 / 7.8.2 |
| Node | compatible Node 22 or 24 as verified in frontend build |
| Frontend | standalone components, strict TypeScript, SCSS, Vitest |
| Tests | JUnit, Mockito, Testcontainers (PostgreSQL/Kafka), WireMock, container and end-to-end smoke tests |
| Quality | JaCoCo (Payment Engine reference 0.8.13), SonarQube |
| CI/CD | GitHub Actions primary; Jenkins complementary local pipeline |
| Deployment | Docker, Docker Compose, later Kubernetes (local kind) |
| Observability | Actuator, Micrometer, Prometheus, Grafana; OpenTelemetry tracing planned |
| API contracts | REST, OpenAPI; versioned Kafka JSON contracts |
| Resilience | timeouts, bounded retry, circuit breaker/rate limits; evaluate compatible Resilience4j |
| Moodle | 4.5.17 LTS local lab (security-only support to Oct 2027), moodlehq/moodle-php-apache:8.3, dedicated PostgreSQL 17.6; local lab runtime validated; institutional target version pending; local_lmscontrol eligibility plugin validated; lab grant exchange validated (49873056973); Java exchange validated; session handle revalidation and category read authorization validated in disposable lab |
| Redis | optional if session/cache/coordination requirements justify |

Do not copy Payment Engine domain code or credentials. Reuse conventions: services/ layout, independent Maven builds, database migrations, outbox and reconciliation, security, CI workflows and local observability/deployment. Introduce dependencies only in the relevant milestone. Do not require a complete Kubernetes/monitoring stack to boot the initial Moodle lab. Local infrastructure passed Infrastructure CI run 49819231080; Academic Service foundation passed Backend CI run 49820703017. The initial Moodle adapter uses Spring RestClient, JDK HTTP transport and Jackson 3; its local contract tests use a JDK HTTP server, with WireMock reserved for more complex contracts. Initial live integration CI run 49821817701 passed host tests but failed container tests (HTTP 303); canonical-origin fix passed all 15 tests in run 49823434750. Identity and gateway foundations committed; Spring Cloud 2025.1.x is compatible with Spring Boot 4.0.x according to official release guidance (https://spring.io/blog/2026/01/29/spring-cloud-2025-1-1-aka-oakwood-has-been-released/); pinned 2025.1.2 passed project CI 49869267301 (https://spring.io/projects/spring-cloud/). OpenAPI and additional service dependencies follow their slices.

Angular workspace reuses the exact dependency manifests/lockfile from the inspected Payment Engine baseline, with only package/project naming and configuration adapted; no domain code copied. Node 22 via Actions, Angular 21.2.0, TypeScript 5.9.3, RxJS 7.8.2 and Vitest 4.0.18 compiled and passed Frontend CI 49946110675. Nginx 1.28.0-alpine static container and Node 22-bookworm-slim build image are provisional lab pins; final integrated runtime CI pending. Verify updates/digests/security before production.
