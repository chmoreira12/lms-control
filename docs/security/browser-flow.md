# Lab browser authorization flow

## Scope
This is an opt-in disposable lab HTTP flow, not a central authenticated session or production SSO. No Gateway auth route, academic access, real user credentials or institutional endpoint. The result pages are public test markers, never authentication evidence.

## Protocol
1. GET http://localhost:18082/auth/lab/start with no query creates a pending transaction (3 minutes). Cookie LMS_LAB_BINDING is host-only, HttpOnly, SameSite=Lax, Max-Age=180 and Path=/auth/lab/callback. Lab HTTP intentionally omits Secure; production must use TLS and Secure.
2. Identity signs state, S256 challenge and absolute expiry using HMAC-SHA256 with the existing independently generated lab bridge secret and domain separator lmscontrol-browser-v1. Redirect only to http://moodle.test:18080/local/lmscontrol/authorize.php. No arbitrary client/redirect parameter.
3. Moodle validates signature and expiry, requires an existing real browser session and effective central access capability. Already-logged-in manager must explicitly confirm in a POST form with sesskey. No issuance on GET; anonymous/student denied. Unknown parameters rejected. Fixed 303 callback with code/state only.
4. Identity callback checks canonical origin, exact parameter cardinality and exactly one binding cookie, atomically consumes state with correct browser binding, redeems code through authenticated backchannel and immediately revalidates opaque Moodle session handle. Fail closed on exchange/authority denial. Success clears temporary binding cookie. Both outcomes redirect to fixed clean test-result pages; no actor, code, handle or central session credential in page/body. Invalid callbacks do not erase a separate active transaction. No business endpoint enabled.
5. The next slice will create central session persistence/rotation, explicit logout and live enforcement only after acceptance.

Security limitations: lab single shared secret, no TLS, no production rate limiting/log redaction yet. State/challenge/signature and callback code/state occur in URLs; no referrer/no-store headers and fixed destinations, but URL logging must be addressed before deployment. Browser result pages do not authenticate. Moodle must already be logged in; no auto-login or institutional SSO redirects. No navigation link or Gateway auth routing yet. Scope classification is not target authorization. Actual browser SameSite/cross-site navigation behavior requires browser-engine testing; Python uses HTTP redirects and cookie jar only. No scheduled cleanup or institutional SSO approval.

## Study commits
- 178b623: signed Moodle request validation and explicit consent, lab guard refactor.
- 6bc7eff: Identity signing, HTTP initiation/callback and conditional exact GET allowlist. Both LMS_BRIDGE_ENABLED and LMS_BROWSER_ENABLED default false.
- 46b05c4: real HTTP protocol test with Moodle fixtures, Identity HTTP server and PostgreSQL Testcontainers; disabled default route tests and CI.
- 26d7c0a: replay with stale binding cookie and logout before callback.

## Local test
Configure the disposable Moodle lab, hosts mapping and ignored .env with fresh LMS_BRIDGE_SECRET; rebuild and upgrade existing plugin if needed (browser increment has no schema change). Seed fixtures. Stop any existing Identity process on 18082. With Java21, Maven, Docker and Python3 from repository root:

```sh
set -a
. ./.env
set +a
cd services/identity-service
IDENTITY_MOODLE_LIVE_TEST=true mvn -B -ntp -Dtest=IdentityMoodleLiveTest,IdentityBrowserLiveTest test
unset LMS_BRIDGE_SECRET
```

The live test enables both flags via properties and binds to 127.0.0.1:18082. It runs a real HTTP client with cookie jar, logs into Moodle fixture accounts, validates consent signature tampering, CSRF, missing/wrong state/binding, successful callback, replay with copied cookie, student denial, category manager, logout before callback and no central session. No real browser engine. Do not print response URLs, codes or credentials. Normal Maven verify tests routes are disabled by default. For manual opt-in host run, start identity-db and Moodle, export LMS_BRIDGE_ENABLED=true LMS_BROWSER_ENABLED=true, then mvn spring-boot:run in identity-service with DB password and secret loaded; log into Moodle in browser first, open fixed start URL. Do not enable the lab flow in a public environment.

## Evidence and next action
Backend CI 49880209352 and Moodle Integration CI 49880209404 passed on 4fae55c, including all three Java builds, container images and integrated application network. Infrastructure CI 49877674401 already passed live handle revocation. Infrastructure CI 49933049610 and Moodle Integration CI 49933049418 passed on 26d7c0a; IdentityBrowserLiveTest ran 1 test and IdentityMoodleLiveTest ran 2 tests, zero failures/errors/skips. Backend CI 49932965313 passed on 46b05c4; subsequent 49933049338 failed only during Academic Docker build because Maven Central returned HTTP 429 resolving the parent POM. All Maven tests passed, integrated application-network job skipped.

## Browser engine acceptance
The HTTP protocol is validated. New pinned Playwright 1.66.0 / Chromium test in tests/containers/moodle_browser_engine.py exercises real browser navigation from Moodle consent to the fixed Identity callback, including SameSite=Lax, HttpOnly host-only cookie, cookie removal, global and category manager success and student denial. No browser trace, screenshot, credentials or callback URL output. CI installs the browser in a temporary Python environment. To run locally, prepare the lab as above, install tests/containers/requirements-browser.txt in a Python virtual environment, run python -m playwright install --with-deps chromium, activate the environment and set IDENTITY_BROWSER_ENGINE_TEST=true in addition to IDENTITY_MOODLE_LIVE_TEST=true when running the existing Maven command. The browser engine test subsequently passed 49936005528. It is intentionally separate from the HTTP protocol test.

## Current validation and next action
Backend CI 49934613352 passed all three matrix jobs and application-network job, including exact JAR comparison, image export/upload/download/load and Compose startup without rebuilding. Infrastructure CI 49934669480 passed. Moodle Integration CI 49934669478 failed only the Chromium method (4 Identity live tests, 1 failure, no skips; HTTP protocol and backchannel passed). Playwright/Chromium installation passed. Original diagnostic did not identify the navigation stage.

## Chromium correction
Commit 4c7f275 adds only the fixed local Identity origin to form-action CSP on the consent page. Chromium may apply form-action to form submission redirects, including 303 (https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Content-Security-Policy/form-action). The previous self-only policy is a plausible cause of the failed navigation, not yet confirmed. The callback remains fixed, POST still targets Moodle, and all other CSP restrictions, HMAC, CSRF, state and PKCE checks remain unchanged. Commit 32b5b59 asserts the policy in HTTP tests and reports only enumerated navigation stage, exception class and form-action-blocked boolean; no raw URLs or cookies. Wait for actual Chromium evidence rather than treating the hypothesis as confirmed.

## Current validation and next
Backend CI 49936005755 passed all four jobs; CentralSessionServiceTest ran 6/6 with no failures/errors/skips. Moodle Integration CI 49936005528 passed IdentityMoodleLiveTest 2/2 and IdentityBrowserLiveTest 2/2 (including Chromium), zero failures/errors/skips. Infrastructure CI 49935826307 passed. The narrow CSP correction and internal session foundation are accepted. Backend CI 49937083703 also passed the isolated remote revocation increment d25ae58; full live revocation and session HTTP acceptance are pending.
The original test-marker flow is retained when LMS_SESSION_ENABLED=false. When all three lab flags are enabled, callback issuance is connected to the central session service; consult [central-sessions.md](central-sessions.md) for current behavior. New [Backend CI](https://github.com/chmoreira12/lms-control/actions/runs/49937465178), [Infrastructure CI](https://github.com/chmoreira12/lms-control/actions/runs/49937465059) and [Moodle Integration CI](https://github.com/chmoreira12/lms-control/actions/runs/49937465039) pending. No academic routes enabled.

The direct session lifecycle subsequently passed CI 49937465039. The optional signed Gateway audience has been added without removing the direct test mode; see gateway-auth.md. The Gateway callback origin is fixed and selected only by a signed edge=gateway field. New CI pending.
