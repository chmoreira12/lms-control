# Identity Service and API Gateway — foundations

## Scope and decisions
Java 21 and Spring Boot 4.0.10 remain aligned with Academic Service. Gateway uses Spring Cloud 2025.1.2 BOM and Gateway Server WebFlux, distinct from the servlet MVC resource services. Official compatibility: https://spring.io/blog/2026/01/29/spring-cloud-2025-1-1-aka-oakwood-has-been-released/ ; https://docs.spring.io/spring-cloud-gateway/reference/spring-cloud-gateway-server-webflux/starter.html . Runtime dependency verification passed Backend CI 49869267301. Moodle-side eligibility and one-time grants are validated; Java grant exchange and pending login transaction persistence are implemented, awaiting CI. Central session issuance and browser HTTP flow are not implemented. See [session bridge guide](../security/moodle-session-bridge.md). Identity uses dedicated PostgreSQL connectivity; Flyway V1 creates only pending login transactions; central session schema remains deferred. No fake credentials or bypass.

| Component | Host | Compose DNS |
|---|---|---|
| Academic | 127.0.0.1:18081 | academic-service:18081 |
| Identity | 127.0.0.1:18082 | identity-service:18082 |
| Gateway | 127.0.0.1:18083 | api-gateway:18083 |

Gateway exposes GET /actuator/health, readiness/liveness, and GET /health/academic and /health/identity. These two explicit routes rewrite to downstream /actuator/health/readiness; they strip credentials and listed untrusted identity headers and Set-Cookie. All other paths/methods are denied. Identity and academic resource services retain their own restrictions. Gateway health reports its own state; downstream readiness is checked separately. No broad route, business endpoint or trusted actor header is configured. Local HTTP and loopback published ports are for development only.

## Run and test
Prepare .env per local-infrastructure.md, then from repo root:

```sh
docker compose -f compose.yaml -f compose.apps.yaml up -d --build --wait api-gateway
curl -fsS http://127.0.0.1:18083/actuator/health/readiness
curl -fsS http://127.0.0.1:18083/health/academic
curl -fsS http://127.0.0.1:18083/health/identity
curl -i http://127.0.0.1:18083/api/v1/auth/session
```

Expected: health UP and last request HTTP 403. Verified by the application-network job of run 49869267301. Each service is independently buildable with Maven clean verify in its directory, using Java 21 and Docker for PostgreSQL Testcontainers in identity/academic. The gateway tests use local HTTP servers for downstream routing; CI also builds and runs the real three-service Compose topology. Stop the local services without volume deletion using docker compose -f compose.yaml -f compose.apps.yaml down.

## Study by commit
- 6c49ba3: identity boundary, independent Maven, PostgreSQL, Testcontainers, Actuator and fail-closed servlet security.
- 61999bb: reactive WebFlux gateway, Spring Cloud BOM, explicit route predicates/filters, reactive security, negative routing tests.
- 7a3370d: Compose DNS and health-based startup ordering.
- e2a81f0: parallel backend matrix and integrated container network verification.

## Evidence and next action
Read-only Moodle integration passed 49823434750 (15/15). Expanded Backend CI [49869267301](https://github.com/chmoreira12/lms-control/actions/runs/49869267301) completed successfully: all three matrix jobs and integrated application-network smoke passed. Continue the Moodle eligibility plugin and then secure actor/session exchange, verifying logout, expiration, replay and capability/context restrictions before any administrative route is exposed. Existing SSO and plugin policy for the institutional target remain unknown.

See [Java identity exchange](../security/identity-exchange.md) for the new internal orchestration and validation commands.

## Container build resilience
On 2026-12-16, Backend CI 49877569605 passed all Java tests but failed Gateway Docker build because Ubuntu security mirror returned a package index with unexpected size. The application-network job was skipped. Commit 4fae55c adds at most three complete APT update/install attempts with 10s/20s delays and refreshed index lists; Acquire::Retries=3 covers transient acquisition failures and APT::Update::Error-Mode=any rejects partial update failure. No integrity/signature check disabled; persistent failure still fails the build. The same fix applies to all three Dockerfiles. New [Backend CI](https://github.com/chmoreira12/lms-control/actions/runs/49880209352) passed; all matrix jobs and application network smoke succeeded. No application behavior changed.

Opt-in browser protocol uses Identity directly on http://localhost:18082 for lab testing only; Gateway routes remain unchanged. See [browser flow](../security/browser-flow.md).

Backend CI now packages the verified JAR and passes the exact container images between jobs rather than rebuilding from source in the network job. See [CI artifact promotion](ci-artifacts.md). Local Compose still uses source builds. Backend CI 49934613352 accepted artifact promotion. Private central session persistence foundation is committed but not wired into browser or Gateway routes; see docs/security/central-sessions.md.

Central browser session lifecycle can now be exercised directly on the Identity loopback origin using LMS_BRIDGE_ENABLED=true, LMS_BROWSER_ENABLED=true and LMS_SESSION_ENABLED=true; all default false. See [central sessions](../security/central-sessions.md). Gateway remains restricted to health routes; do not expose the lab HTTP flow publicly. New CI pending.

Optional compose.auth.yaml activates Gateway-mode browser login and resource actor resolution with three separate credentials. Default Compose remains health-only. See [Gateway auth guide](../security/gateway-auth.md) for the full lab command, live CI and limitations. No production deployment.

The Gateway baseline passed 49939787636/49939787980. Optional LMS_CATEGORY_READ_ENABLED=true must be configured before creating/recreating Moodle and the auth overlay services; see docs/domains/categories-read.md. New category CI pending.

The category baseline passed 49944034086/49944123789/49944123895. Optional UI overlay compose.ui.yaml serves Angular on the same Gateway origin /ui/; no separate public static port or cross-origin cookie setup. See [frontend guide](frontend.md). New UI live validation pending.
