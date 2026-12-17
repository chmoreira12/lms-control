# Central session lifecycle — opt-in disposable lab

## Acceptance history
Backend CI 49936005755 passed all four jobs; CentralSessionServiceTest ran 6/6 with no failures/errors/skips. Moodle Integration CI 49936005528 passed IdentityMoodleLiveTest 2/2 and IdentityBrowserLiveTest 2/2 (including Chromium), zero failures/errors/skips. Infrastructure CI 49935826307 passed. The narrow CSP correction and internal session foundation are accepted. Backend CI 49937083703 also passed the isolated remote revocation increment d25ae58; Backend CI 49937465178 passed all four jobs and CentralSessionServiceTest 8/8. Moodle Integration CI 49937465039 passed IdentityMoodleLiveTest 2/2, IdentityBrowserLiveTest 2/2 and CentralSessionLiveTest 2/2, with no failures/errors/skips. Infrastructure CI 49937465059 passed explicit authenticated handle revocation and regression. Direct lab central session lifecycle accepted.

## Study by commit
- e2a4507: Flyway V2 central_session, opaque random 256-bit token, SHA-256 digest persistence, authority-bound expiration, internal lifecycle and six PostgreSQL tests. Accepted.
- d25ae58: authenticated Moodle revoke.php, per-handle lock/idempotent deletion, Java SessionRevoker port and REST adapter, contract and live revocation checks.
- 2c46d19: explicit activation of session service, token rotation in verified callback, host-only cookie, live session status, local-first logout with remote revocation, exact Origin/custom-header guard and additional PostgreSQL tests.
- 95313d6: actual HTTP and Chromium lifecycle tests, separate Maven invocation and disabled-by-default route regressions.

## HTTP contract (lab only)
All three flags LMS_BRIDGE_ENABLED, LMS_BROWSER_ENABLED, LMS_SESSION_ENABLED must be true; default false. The separate session flag preserves the original public test-marker mode if disabled. Identity origin is fixed http://localhost:18082; Moodle is http://moodle.test:18080. Start with a real Moodle manager session and follow GET /auth/lab/start, consent and callback as browser-flow.md describes.
- Successful callback consumes state, redeems code, revokes an existing presented session token if any, verifies authority and issues a fresh cookie LMS_LAB_SESSION, host-only, HttpOnly, SameSite=Lax, Path=/auth/lab, max age bounded by absolute authority expiry (up to 15 minutes). It clears the binding cookie. Public verified/denied pages are not proof of authentication.
- GET /auth/lab/session: revalidates Moodle on every request, responds 200 with authenticated=true and scope only, 401 and clears cookie on missing/invalid/expired session, 503 on unavailable/unconfirmed authority. No actor ID or authority handle in browser payload. No positive cache.
- POST /auth/lab/logout: exact single Origin http://localhost:18082 and X-LMS-CSRF: logout, no query string. No CORS. 204 clears cookie and removes local session plus remote handle; 503 clears cookie and reports incomplete remote revocation if backchannel fails after local deletion. Repeated local logout is idempotent. GET logout and arbitrary API routes denied. Spring's default CSRF filter is bypassed only for this specific opt-in POST; the controller enforces the replacement exact-origin/custom-header policy. Other routes remain denied.
- Moodle revoke.php requires the same strong lab bridge credential, locks by handle digest, deletes the handle idempotently and does not terminate Moodle login. Java does not retry automatically. Local deletion happens first, including in a remote outage; remote handle remains bounded by its expiry if revocation cannot be confirmed. No durable retry queue yet. Re-authentication through a fresh grant may create a new session.

## Persistence and boundaries
The browser token is not stored raw. Identity DB stores its hash, actor ID/scope, raw opaque remote authority handle and expiry. Raw remote handle is required for the backchannel; production encryption/key management/retention and access controls still need review. Local expiry is min(15 minutes, authority expiry). Authenticate rechecks active local row after remote validation; denial does not eliminate races after the check. Target operation capabilities must be checked separately. Logout removes one central session; it does not log out Moodle or other independently established sessions. Unique active authority handle is not a permanent tombstone; only single-use callback may issue a session. No central principal or academic access. No TLS/Secure cookie in loopback HTTP lab; production requires TLS, institutional SSO approval, credential separation/rotation, rate limiting, query-log redaction and trusted internal authentication. Cookie host scope does not isolate local ports; use dedicated HTTPS origin in production.

## Validation
Use only disposable LMSLAB with ignored .env, hosts entry, synthetic fixtures and optional bridge secret. Rebuild Moodle for new plugin code; existing database upgrade remains separately unverified. With Java21, Maven, Docker, Python and pinned Playwright/Chromium as browser-flow.md describes:

```sh
set -a
. ./.env
set +a
cd services/identity-service
mvn -B -ntp -Dtest=CentralSessionServiceTest test
IDENTITY_MOODLE_LIVE_TEST=true IDENTITY_BROWSER_ENGINE_TEST=true mvn -B -ntp -Dtest=CentralSessionLiveTest test
unset LMS_BRIDGE_SECRET
```

The new live test enables all three flags and binds 127.0.0.1:18082. Run separately from IdentityBrowserLiveTest to avoid a defined-port context conflict. HTTP tests check anonymous, rotation and old token denial, CSRF and method denial, logout/idempotency, preservation of Moodle login, category manager, Moodle logout and blocked academic API. Chromium tests exercise real consent navigation and cookie rotation, then use the browser context API request for logout and verify denial. The prior marker-only tests still run separately. No credentials or browser traces in logs. Eight internal PostgreSQL scenarios include remote failure after local deletion and single remote revocation call.

New [Backend CI](https://github.com/chmoreira12/lms-control/actions/runs/49937465178), [Infrastructure CI](https://github.com/chmoreira12/lms-control/actions/runs/49937465059), [Moodle Integration CI](https://github.com/chmoreira12/lms-control/actions/runs/49937465039) completed successfully; direct lab session lifecycle accepted.

## Next
See [gateway-auth.md](gateway-auth.md) for the next committed optional Gateway mode. Direct mode remains available for regression tests; Gateway mode has a different fixed origin and cookie path. New integrated validation pending. Do not expose academic operations before target capability checks. Phase 05 remains open.
