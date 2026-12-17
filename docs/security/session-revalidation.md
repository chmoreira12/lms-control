# Live Moodle session revalidation — lab increment

## Purpose and scope
A successfully redeemed grant is not a central session. The Identity Service needs to verify that the same Moodle browser session still exists and its actor remains eligible before accepting any future protected operation. ADR-0003 applies. This increment implements the authority protocol, not its enforcement in public HTTP endpoints.

## Contract
- Plugin version 2026121602 adds local_lmscontrol_handle through XMLDB install/upgrade. A random 256-bit handle is returned only through the authenticated redemption backchannel. Moodle stores its SHA-256 digest, original session digest, userid and expiresat. No raw Moodle session ID or handle is stored in Moodle.
- Redeem response: userid, scope (system/category), handle (64 lowercase hex), expires_at (epoch seconds). Absolute handle TTL 900 seconds; validation does not extend it. This is a maximum, not permission to outlive Moodle.
- POST /local/lmscontrol/validate.php requires the same independently configured lab service secret and the handle in the form body. No browser cookies or query credentials. Returns userid, current scope and expires_at on success; 401 for invalid service secret and 403 for invalid, expired or revoked handle. No raw handle in the response.
- session_handles::live_actor uses Moodle session manager to match the exact original session digest and verify session_exists, then checks current effective capabilities. Denials remove the handle under a Moodle lock. If an observed loss of eligibility is later reversed, the removed handle does not revive. No positive caching.
- Java SessionRevalidator verifies the expected actor, scope and expiry against the current response and refuses authority errors, malformed responses and expired credentials. This is not per-category authorization; scope is only entry classification. No automatic application-level retry or redirect.
- Point-in-time checks have a race with subsequent changes in Moodle. Future operations must verify operation-specific permission in Moodle at execution time. Session_exists is not a complete external SSO/auth-hook check. No production TLS or secret rotation yet. No public login/callback/cookie, central session issuance or business routes. Central logout/explicit handle revocation and scheduled privacy cleanup remain pending. No institutional deployment.

## Study order
- 067c1f2: Moodle schema, opaque handle issue/validation and synchronized Java redemption contract.
- d940490: Java SessionRevalidator port, backchannel adapter, strict response checks and tests; real IdentityMoodleLiveTest exercises valid and unknown handles.
- 2bcdeee: live Moodle smoke test for original-session logout, expiry and capability removal. The expiry case simulates an expired persisted fixture; it does not wait fifteen minutes. Capability test removes and restores only the synthetic category manager assignment using Moodle's internal CLI APIs. It verifies the denied handle does not reactivate.

## Local validation
Use only the disposable LMSLAB and existing .env/hosts setup. Optional LMS_BRIDGE_SECRET must be set. From repository root after rebuilding and upgrading an existing lab:

```sh
docker compose up -d --build moodle
docker compose exec -T -u www-data moodle php admin/cli/upgrade.php --non-interactive
set -a
. ./.env
set +a
python3 tests/containers/moodle_session_handles.py
cd services/identity-service
mvn -B -ntp clean verify
IDENTITY_MOODLE_LIVE_TEST=true mvn -B -ntp -Dtest=IdentityMoodleLiveTest test
unset LMS_BRIDGE_SECRET
```

Fresh install uses regular install/seed instead of upgrade. Never log secrets or handle values. Existing upgrade path still needs separate acceptance.

## Evidence and next action
Previous Java exchange acceptance: Backend CI 49875212664, Infrastructure CI 49875212399, Moodle Integration CI 49875212372 (2 live Identity tests, none skipped). Infrastructure CI 49877674401 completed successfully; logs confirm exact originating session logout, persisted expiry and capability removal/restoration. Moodle Integration CI 49877569517 completed successfully (IdentityMoodleLiveTest 2 tests, no failures/errors/skips). Backend CI 49877569605: all three Maven test jobs passed, but Gateway image build failed during apt-get update (Ubuntu security mirror package index size mismatch); integrated application network job skipped. Commit 4fae55c adds bounded APT retries across the three Java Dockerfiles, without bypassing integrity checks. Backend CI 49880209352 and Moodle Integration CI 49880209404 passed on 4fae55c, including all three Java builds, container images and integrated application network. Infrastructure CI 49877674401 already passed live handle revocation. The previous container regression is accepted. Browser protocol implementation follows in [browser-flow.md](browser-flow.md), with new CI pending. No central session or business authorization yet.

Explicit authenticated handle revocation is now implemented in revoke.php, using the same per-handle lock as validation. Idempotent deletion preserves original Moodle login. See [central sessions](central-sessions.md) for local-first logout and failure semantics. Runtime acceptance of this new endpoint awaits CI.
