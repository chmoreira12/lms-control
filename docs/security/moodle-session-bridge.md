# Moodle session bridge — first increment

Design: [ADR-0003](../adr/0003-moodle-session-bridge.md). This is a disposable lab implementation, not production SSO. Moodle remains authoritative. Current Java services and Gateway still deny administrative routes.

## Current implementation
- local_lmscontrol plugin lives in moodle-plugin/local/lmscontrol. Moodle 4.5+ version registration, English and Brazilian Portuguese strings.
- db/access.php declares local/lmscontrol:accesscentral at category level, with manager archetype as initial default. Moodle checks effective grants at system/category context; no role-name test or automatic site-admin shortcut. Existing institutional roles require explicit review.
- classes/access/eligibility.php checks the actual browser user. System grant returns system; otherwise the first permitted category returns category. This classification is not an allowed-category list or authorization for any operation. It scans categories using Moodle internal DML and access APIs only; scale/performance review is pending.
- POST /local/lmscontrol/eligibility.php requires Moodle login and valid sesskey; success returns {"eligible":true,"scope":"system"} or {"eligible":true,"scope":"category"}. Anonymous 401, forbidden 403, wrong method 405; no-store headers. No user ID, raw session, token, code, redirect or administrative data returned. No navigation link or central login flow yet.
- Moodle image uses Compose additional_contexts for a narrow plugin build context. No .env or repository root is copied into the image. Docker Compose 2.17+ / BuildKit required.

## Run locally
Configure .env and hosts mapping per local-infrastructure.md. For an already installed disposable lab:

```sh
docker compose up -d --build moodle
docker compose exec -T -u www-data moodle php admin/cli/upgrade.php --non-interactive
docker compose exec -T -u www-data moodle php /opt/lms/seed.php --verify
set -a
. ./.env
set +a
python3 tests/containers/moodle_eligibility.py
```

For a fresh database use the regular installation and seeding commands instead. Never run this against a real Moodle. The smoke test logs into the actual Moodle dashboard, extracts its logout sesskey, checks system/category managers, denies teacher/student, rejects forged actor fields, invalid sesskey, anonymous and wrong-method requests, and verifies a copied old Moodle cookie is denied after logout. It does not prove central session revocation or operation-specific category isolation.

## Validation and next
Backend CI [49869267301](https://github.com/chmoreira12/lms-control/actions/runs/49869267301) passed. New plugin infrastructure [49871586441](https://github.com/chmoreira12/lms-control/actions/runs/49871586441) and read-only regression [49871586408](https://github.com/chmoreira12/lms-control/actions/runs/49871586408) were queued at checkpoint. No successful plugin runtime or logout test claimed yet. Verify before continuing.

Next verify Moodle session lifecycle APIs and design secure one-time exchange (browser state and PKCE, server authentication, atomic use, expiry, live session/capability checks) as ADR-0003 describes. Do not enable central session issuance or protected endpoints until the required negative tests pass. Actual institutional SSO and plugin permission are unknown.

References: https://moodledev.io/general/development/policies/security/unauthorised-access ; https://phpdoc.moodledev.io/4.5/da/d16/group__core__access.html
