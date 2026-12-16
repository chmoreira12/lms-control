# Identity Service — Java grant exchange and login transaction

## Scope
Lab-only internal Java orchestration. No public login endpoint, callback, cookie issuance, redirect or authenticated central session. Existing Gateway and resource-service routes remain denied. Moodle remains authoritative.

## Implementation and study order
- 4d11c56: GrantRedeemer port, RedeemedActor, sanitized GrantExchangeException, MoodleGrantClient and conditional configuration. Spring RestClient + JDK transport sends fixed POST to http://moodle.test:18080/local/lmscontrol/redeem.php, code/verifier in body and separately configured secret in header. No Moodle cookie or probe token, redirect following or application-level retry. Public configuration accepts only the canonical disposable lab origin. Original actor contract contained userid and scope; the subsequent session-revalidation increment extends it to include an opaque handle and absolute expiry. See session-revalidation.md. Isolated HTTP contract tests use a package-private loopback test seam.
- dd09519: Flyway V1 login_transaction table, LoginTransactionStore (JdbcTemplate) and LoginTransactionService. Generate independent 32-byte random state, browser binding and PKCE verifier. SHA-256 digests for state and binding, S256 challenge, 3-minute expiry, transient verifier in service-owned DB. PostgreSQL DELETE RETURNING checks state/binding/expiry and consumes exactly once before remote redemption; concurrent callbacks cannot obtain the verifier twice. Remote failure consumes the transaction, requiring fresh login. Testcontainers exercises actual PostgreSQL and concurrent callbacks with a controlled redeemer. Expired entries removed opportunistically; scheduled cleanup and encrypted verifier storage/DB hardening remain future production concerns.
- ae6a897: IdentityMoodleLiveTest starts real PostgreSQL via Testcontainers, creates Java-owned transactions, supplies challenge to a test-only Python helper which logs into actual lab Moodle, and redeems real grants with Java. Tests system/category manager, wrong browser binding, replay and logout before redemption. This test drives internal methods, not an HTTP browser callback. Host-side integration only; previous academic network tests are unchanged.

## Validate
Prepare the disposable Moodle lab, enable the optional LMS_BRIDGE_SECRET (random 64 hex characters in ignored .env), rebuild/upgrade plugin and seed per moodle-grants.md. With Java 21, Maven, Docker and Python 3, from repo root:

```sh
set -a
. ./.env
set +a
cd services/identity-service
mvn -B -ntp clean verify
IDENTITY_MOODLE_LIVE_TEST=true mvn -B -ntp -Dtest=IdentityMoodleLiveTest test
unset LMS_BRIDGE_SECRET
```

The opt-in live test enables lms.bridge.enabled via test properties; normal app configuration keeps it off. Do not enable shell tracing or log codes/verifiers/secrets. The Python helper is test-only. No Compose app wiring for bridge secret is needed yet.

## Evidence and next
Previous grant CI 49873056973 and regression 49873056840 passed. New Backend CI [49875212664](https://github.com/chmoreira12/lms-control/actions/runs/49875212664), Infrastructure CI [49875212399](https://github.com/chmoreira12/lms-control/actions/runs/49875212399) and Moodle Integration CI [49875212372](https://github.com/chmoreira12/lms-control/actions/runs/49875212372) completed successfully. IdentityMoodleLiveTest ran 2 tests, 0 failures/errors/skips; backend matrix and network job passed. Existing Moodle upgrade remains unverified.

Next: establish a real browser initiation/consent/callback flow with exact allowed client/redirect, HttpOnly binding cookie, state and PKCE; no arbitrary return URL. The opaque handle and live revalidation increment is now committed; see [session revalidation](session-revalidation.md) and verify its new CI. Do not issue central sessions until both browser binding and ongoing revalidation are verified. Institutional SSO, TLS, secret rotation, CSRF, retention and operation-specific actor authorization still need work.

The next browser HTTP increment has been committed; see [browser-flow.md](browser-flow.md). Session handle revalidation passed live and infrastructure CI, and container recovery passed 49880209352. Browser HTTP validation remains pending.
