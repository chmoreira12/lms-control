# Gateway authentication and private actor resolution — disposable lab

## Accepted baseline
Backend CI 49937465178 passed all four jobs and CentralSessionServiceTest 8/8. Moodle Integration CI 49937465039 passed IdentityMoodleLiveTest 2/2, IdentityBrowserLiveTest 2/2 and CentralSessionLiveTest 2/2, with no failures/errors/skips. Infrastructure CI 49937465059 passed explicit authenticated handle revocation and regression. Direct lab central session lifecycle accepted.

## Study commits
- 2874023: signed optional edge=gateway audience in Moodle/Identity, exact callback and CSP, Gateway credential verification at Identity, root-path cookie in gateway mode.
- b4e2be1: exact Gateway browser routes, independent secret injection, incoming header sanitization, narrow logout CSRF delegation and timeouts.
- 9e9350f: private POST /internal/v1/academic/actor at Identity, independent Academic client secret, strict form/token contract, live revalidation, actor ID/scope only in service response.
- 0feb720: Academic resource access diagnostic, separate Gateway credential, RestClient backchannel and strict response mapping; exact Gateway GET route.
- 1df006c: optional Compose auth overlay and disposable secret wiring; HTTP and Chromium end-to-end tests using real application containers.
- 718001f: Spring Framework 7 compatibility correction (HttpHeaders.headerNames replaces keySet), no inbound forwarded-origin processing.

## Request flow
1. Browser starts at http://localhost:18083/auth/lab/start, the fixed Gateway lab origin. Gateway accepts exact routes/methods, removes incoming authorization, actor, forwarding and internal secret headers, replaces the Gateway-to-Identity credential, forwards cookie/Origin/custom CSRF header as appropriate.
2. Identity gateway mode requires this independent credential; signs state, PKCE challenge, expiry and edge=gateway. Moodle verifies signature and current manager session/consent, allows only selected fixed callback, returns code/state to Gateway. Direct test mode still uses 18082 but cannot be selected by an untrusted parameter.
3. Identity consumes transaction and issues host-only HttpOnly SameSite=Lax cookie, Path=/ in gateway mode (direct test path /auth/lab). No raw Moodle cookie transfer. Logout through Gateway delegates to Identity exact Origin and custom-header CSRF guard. Direct Identity browser endpoints reject missing edge credential when gateway mode active.
4. GET /api/v1/access/check is the first resource diagnostic. Gateway sanitizes browser identity/internal headers and injects a separate Gateway-to-Academic credential. Academic independently checks it, extracts exactly one session cookie and POSTs the token to Identity /internal/v1/academic/actor with its own credential. Identity resolves only a server-derived live actor and returns actorId/scope, never the Moodle handle. Academic returns only authenticated/scope to browser; no positive cache. Missing/invalid token denied; service/authority error fails closed. Private Identity route is never exposed by Gateway.
5. No category, course, user or enrollment routes. Scope is not target authorization; actual business reads/writes require live Moodle operation-specific capability checks at execution. Controller-based diagnostic is not a general Spring Security principal or full authorization filter.

## Configuration and commands
All activation flags default false. In ignored .env for an installed/seeded disposable lab, configure LMS_BRIDGE_SECRET and three independently generated lowercase 64-hex secrets (LMS_GATEWAY_IDENTITY_SECRET, LMS_GATEWAY_ACADEMIC_SECRET, LMS_ACADEMIC_IDENTITY_SECRET). Each shared secret is provisioned only to its two endpoints; do not reuse, print or commit. No TLS in this local lab, only loopback published ports. Default Compose still runs health-only.

```sh
docker compose up -d --build moodle
docker compose -f compose.yaml -f compose.apps.yaml -f compose.auth.yaml up -d --build --wait api-gateway
```

If fresh database, use existing Moodle install/seed instructions first. Rebuild existing Moodle; no schema change in this increment. Log into Moodle at http://moodle.test:18080, then navigate to http://localhost:18083/auth/lab/start. Consult http://localhost:18083/auth/lab/session or /api/v1/access/check. To validate the full suite in lab with Java21/Maven/Docker/Python/Playwright installed, use bash tests/containers/run_gateway_live.sh from repo root; it packages the services for this live workflow, builds the runtime-only images, starts the CI/auth overlays and exercises real browser navigation. Backend CI separately promotes the exact Maven-verified images. Shut down without deleting existing volumes using docker compose -f compose.yaml -f compose.apps.yaml -f compose.auth.yaml down.

## Test evidence and limitations
- First Backend CI 49939072813 on 0feb720: Identity and Academic jobs passed; Gateway failed compilation due to keySet() removed from Spring Framework 7 HttpHeaders; application network skipped. Earlier Gateway runs superseded. Corrected 718001f uses headerNames; revalidation pending. Reference: https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/http/HttpHeaders.html .
- New [Backend CI](https://github.com/chmoreira12/lms-control/actions/runs/49939391115) and [Moodle Integration CI](https://github.com/chmoreira12/lms-control/actions/runs/49939391133) on 718001f queued when checked. [Infrastructure CI](https://github.com/chmoreira12/lms-control/actions/runs/49939266765) on 1df006c in progress; final fix only changes Gateway. New live CI tests signed audience tampering, actual browser consent, spoofed identity/secret headers, unauthorized direct calls, private route denial, system/category manager, logout/CSRF and stale cookie denial. No new pass claimed.
- HTTP service secrets, not production workload authentication; production requires TLS, mTLS/scoped workload credentials, rotation, private service network/no direct published ports, secure cookies and dedicated host (localhost cookies are shared across ports), log redaction, rate limits, cleanup/privacy and institutional SSO approval. No durable remote revoke retry. No target-context permissions or academic data yet. The live workflow currently packages independently from the Backend CI artifact pipeline; no production promotion is implied.
- Next: verify corrected pipelines; then implement a narrow Moodle-backed category listing with explicit operation-specific permissions and an authenticated delegated actor mechanism. Do not use scope or user-supplied IDs as authorization. Add tests for category manager isolation and revoked access. Phase 05/03 remain open.
