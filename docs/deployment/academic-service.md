# Academic Service — foundation

This independently buildable service owns academic integration and operational records, not Moodle master data. Java 21, Spring Boot 4.0.10 and Maven match the Payment Engine baseline. Current implementation has no functional academic API; a read-only Moodle adapter is available when explicitly enabled. See [site probe](../integrations/site-probe.md). All routes are denied except anonymous GET health probes. No local credentials or authentication bypass are provided. The temporary deny-all AuthenticationManager must be replaced by verified Moodle-backed resource-server security in phase 05.

## Run and verify
Prerequisites: JDK 21, Maven, Docker with Compose v2; prepare all required passwords in the ignored .env as documented in the local infrastructure guide. For host execution:

```sh
docker compose up -d --wait academic-db
set -a
. ./.env
set +a
cd services/academic-service
mvn -B -ntp clean verify
mvn spring-boot:run
```

Alternatively, from repository root, start the packaged service and its DB:

```sh
docker compose -f compose.yaml -f compose.apps.yaml up -d --build academic-service
curl -fsS http://127.0.0.1:18081/actuator/health/readiness
curl -i http://127.0.0.1:18081/api/v1/courses
```

Expected: readiness UP with no detailed health payload, academic path HTTP 403. The foundation behavior was verified by Backend CI run 49820703017; newer integration changes require revalidation. Host database port 15434; container DNS academic-db:5432. Never set DB_URL to the Moodle database. Health readiness includes database state; liveness does not.

## Study sequence
1. Bootstrap and security (326de46): Maven parent and starters, dependency injection, SecurityFilterChain, deny by default, Actuator, HTTP integration tests.
2. Persistence (6811ce0): service-owned PostgreSQL, JPA configuration, Flyway versioned schema, Testcontainers and migration assertions. V1 creates academic_operation with constraints and a correlation index; there is no operation writer or state-transition implementation yet. Do not use this table as proof of idempotency or audit.
3. Container (8911edc): multi-stage Maven build, non-root runtime, readiness healthcheck and Compose overlay.
4. CI (68b0fe6): Maven clean verify, JaCoCo artifact, image build, isolated PostgreSQL/container readiness and denied-route smoke check.

## Validation and next
Infrastructure passed run 49819231080. Academic foundation passed [Backend CI run 49820703017](https://github.com/chmoreira12/lms-control/actions/runs/49820703017). New Moodle integration changes await their own CI results. OpenAPI, error contract, additional Moodle API functions, service authentication, Gateway and remaining services are future slices; Micrometer registry is included but Prometheus endpoint is not exposed. Do not deploy this foundation to a real environment.
