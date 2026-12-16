# Moodle one-time authorization grant — lab increment

Design: ADR-0003. This increment is not a full SSO flow or production deployment. It does not issue a central session or expose business routes. All Java security boundaries remain unchanged.

## Contract and implementation
- Plugin version 2026121601: XMLDB fresh-install and upgrade schema local_lmscontrol_grant. Stores SHA-256 code digest, SHA-256 original Moodle session ID digest, actor ID, S256 challenge and expiresat; unique code digest index. No raw code, verifier or Moodle session cookie stored.
- POST /local/lmscontrol/issue.php (browser, real Moodle session, valid sesskey, challenge): returns code and expires_in=60; rejects anonymous, guest, impersonation, disallowed actor and invalid challenge. No browser redirect or client-selected actor.
- POST /local/lmscontrol/redeem.php (backchannel only, X-LMS-Bridge-Secret, code, verifier): secret checked in constant-time, verifies S256, serializes by digest with Moodle Lock API, consumes once, confirms exact original session still exists and rechecks user eligibility. Current response returns userid, system/category scope, opaque server-side handle and absolute expires_at (epoch seconds); see session-revalidation.md. Invalid/replayed/expired grants denied. No central credential or cookie returned. No URL/query secret or redirect parameter accepted.
- Both endpoints require the disposable lab guards and optional separately provisioned 64-character hex secret. Disabled by default. Do not deploy to production: no TLS in lab; service authentication is a single lab shared secret, not a production credential rotation scheme.
- Moodle manager::get_sessions_by_userid and session_exists are public APIs; session_exists checks the record, backend and timeout but does not run auth hooks. A hashed original session is matched against that actor's session records without touching expiry or transferring the cookie. Institutional SSO lifecycle remains unresolved. This check is at redemption only, not ongoing central session revocation.

References: https://raw.githubusercontent.com/moodle/moodle/v4.5.17/lib/classes/session/manager.php ; https://moodledev.io/docs/4.5/apis/core/lock .

## Local validation
Only in the disposable installed LMSLAB. Add a fresh random LMS_BRIDGE_SECRET to ignored .env using a secure editor (openssl rand -hex 32); never print/log/commit it. From root:

```sh
docker compose up -d --build moodle
docker compose exec -T -u www-data moodle php admin/cli/upgrade.php --non-interactive
set -a
. ./.env
set +a
python3 tests/containers/moodle_grants.py
unset LMS_BRIDGE_SECRET
```

Fresh installs use the existing install and seed steps. To disable, clear the optional secret in .env and recreate Moodle. Do not delete volumes. The Python test uses real Moodle logins; tests invalid secret, verifier, sesskey, actor spoofing, scope, replay, simultaneous redemption, logout with another same-user session still present, and 60-second expiry. No secret or code output expected. The CI generates and masks disposable secret. Moodle Integration CI runs normal read-only regression with grant endpoints disabled.

## Remaining work
- Grant and regression CI passed; validate existing-lab upgrade path separately (fresh install does not prove upgrade).
- Identity Service: internal server-owned transaction/state/PKCE and backchannel adapter committed; see identity-exchange.md. Actual browser cookie/callback/redirect still pending. Do not treat this JSON issue endpoint as complete interactive authorization. No sessions until full browser binding and live revalidation protocol are tested.
- Session-handle persistence/revocation, authenticated internal transport, CSRF and secure cookie rotation, operation-specific context tests; production TLS, auth hooks/SSO integration, scheduled deletion/privacy provider, rate limits, audit and credential rotation.
- Existing category scanning and lock backend behavior require load and multi-replica verification; no production security claim.

## Evidence
Previous eligibility passed Infrastructure CI 49871586441 and Moodle Integration CI 49871586408. New [Infrastructure CI](https://github.com/chmoreira12/lms-control/actions/runs/49873056973) and [Moodle Integration CI](https://github.com/chmoreira12/lms-control/actions/runs/49873056840) completed successfully; logs confirm PKCE, single use, exactly one concurrent success, originating-session logout and expiry. Java exchange CI subsequently passed. New session handle revalidation CI pending. 
