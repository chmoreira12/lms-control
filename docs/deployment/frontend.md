# First Angular workspace — category read

## Scope and current evidence
Backend CI 49944034086, Infrastructure CI 49944123789 and Moodle Integration CI 49944123895 completed successfully. Verified actual category test marker for hierarchy, context isolation, live capability changes, parent redaction and logout, plus six Identity live tests (zero failures/errors/skips). Initial category read slice accepted in the disposable lab.
Frontend CI 49946110675 on 857e6eb passed npm ci, 9/9 Vitest tests (3 files) and production Angular build (160.00 kB initial, 46.66 kB estimated transfer). Intermediate failures 49945570324/49945796748/49945929099/49946023948 were asynchronous test timing/teardown issues, superseded by the green run. Backend CI 49946023949 on 0e0424a and final Infrastructure CI 49946286900 / Moodle Integration CI 49946286820 on a4b4b6f were in progress at checkpoint. Later changes after the frontend run affect integration tests/CI only. No full new UI live acceptance claimed.

## Study order
- 2c030fc68e0556289ccbc5f448e90b4c32751f28 — Angular workspace, exact reference pins/lockfile, strict compiler, Frontend CI.
- 5f58d719423b9b1d604d8ce2958fbbb788deeedb — typed category API, bounded pagination, validated tree and tests.
- 9a19a21d54abc9ded3e3f4392b5e1de299c75631 — responsive Portuguese workspace, session states, search, hierarchy controls and UI tests.
- 84286f60a2bb14a09679badb6b7e3f2a7bf6ef33 — async pagination test synchronization and TestBed teardown.
- 0e0424a7c338b3125416262f416bd0efcb489160 — static frontend image, Nginx CSP, Gateway /ui/ route and optional UI overlay.
- 857e6eb7c2ed2c3ba2fcfe0c94cc9db66b9d8657 — UI test waits for actual asynchronous state.
- 1b50b7016bd475a17c7f6c469f4cef56dbbad62f — extended Moodle pagination and hidden-category tests.
- a4b4b6f2dc69a99b77ef6ad45871d810f2d643fb — real Angular Chromium E2E and integration CI.

## Stack and UI
Angular 21.2.0 standalone, TypeScript 5.9.3 strict, RxJS 7.8.2, SCSS, Vitest 4.0.18, Node 22 (same dependency baseline as Payment Engine). The UI is a responsive Portuguese administration workspace: category metrics, parent/child hierarchy, local accent-insensitive search with ancestor paths, expand/collapse, visible/hidden status, empty/error/loading/denied states, session scope and logout. Courses/users are explicitly unavailable. No fabricated academic data. Optional write controls and actor-owned history now exist when the separate operation endpoint is enabled; see categories-write.md. All data is fetched from existing APIs. Tree rejects duplicate IDs, missing parents/cycles and invalid cursors; page limit 25 (up to 1250 records), failure clears data rather than silently presenting a partial tree. Category IDs and hierarchy are already filtered by Moodle. Data is held in memory; refresh clears and revalidates, logout clears before request, old asynchronous requests cannot overwrite newer state. Session is not continuously polled; a displayed snapshot may remain until refresh/navigation. Server remains authoritative for every new operation.

## Run in disposable lab
Use the existing hosts entry for moodle.test and synthetic Moodle data, ignored .env with all independent bridge credentials, LMS_CATEGORY_READ_ENABLED=true. For an existing installed/seeded lab, recreate Moodle with flag before starting UI:

```sh
docker compose up -d --build moodle
docker compose -f compose.yaml -f compose.apps.yaml -f compose.auth.yaml -f compose.ui.yaml up -d --build --wait api-gateway
```

Fresh lab must install and seed first using existing docs. Navigate to http://localhost:18083/ui/. If signed out, open Moodle and log in with a synthetic manager; select Entrar pelo Moodle, consent, and the fixed Gateway callback returns to /ui/. A failed consent still returns the prior plain denied marker; return manually to /ui/. No token in local storage. Frontend uses same-origin API URLs /auth/lab/session, /api/v1/categories and POST /auth/lab/logout, custom X-LMS-CSRF header. Only HttpOnly cookies carry credentials. The UI overlay does not expose Nginx separately; default Compose/auth mode remains unchanged when UI overlay absent. Gateway's /ui/** GET-only static route strips request headers except ordinary content negotiation/user-agent and strips Set-Cookie; static hosting has restrictive CSP and no-store. Angular needs inline styles; no inline script allowed. No arbitrary SPA proxy. Node build image is a floating Node22 minor tag, Nginx pin 1.28.0-alpine; production pin digests and hardening still needed.

## Test
```sh
cd frontend
npm ci --no-audit --no-fund
npm test
npm run build
```

Standalone ng serve is only a development shell, not a working auth flow; real UI uses Gateway. Full lab test from repository root, with Java21/Maven/Docker/Python/Playwright and seeded Moodle, flag enabled on Moodle:

```sh
LMS_UI_TEST=true bash tests/containers/run_gateway_live.sh
```

It runs original Gateway tests, extended category fixtures and then creates UI overlay and executes Chromium test (anonymous shell, real Moodle login, consent, context isolation, tree interaction, search, mobile overflow and logout). No credential-bearing diagnostics. Extended tests add 56 named synthetic categories (55 pagination roots + one hidden child) to disposable fixture data and restore temporary role override. Do not run in institution. CI destroys disposable volumes at cleanup; local test retains added fixture categories. 
- [Frontend CI](https://github.com/chmoreira12/lms-control/actions/runs/49946110675) passed.
- [Backend CI](https://github.com/chmoreira12/lms-control/actions/runs/49946023949), [Infrastructure CI](https://github.com/chmoreira12/lms-control/actions/runs/49946286900), [Moodle Integration CI](https://github.com/chmoreira12/lms-control/actions/runs/49946286820) in progress at checkpoint. Verify actual "Categories extended:" and "Frontend: real Angular login" markers and complete final runs. 
- No screenshots or runtime UI inspection accepted yet. After green, profile category scan budget and design write authorization, durable audit/journal and idempotency before mutations. No production deployment.

## Read UI acceptance and mutation UI increment
Accepted baseline: Backend CI 49946023949, Frontend CI 49946110675, Infrastructure CI 49946286900 and Moodle Integration CI 49946286820 all completed successfully, including extended real category pagination/hidden capability and real Angular Chromium interaction.
Category form actions (create, rename, move and visibility), explicit confirmation and operation history are now implemented. The mutation API flag is independent, off by default; the original read UI is preserved. Final mutation Chromium validation pending; see [category write guide](../domains/categories-write.md).

Moodle Integration CI 49951969671 on 5edef67 completed successfully. Logs explicitly confirmed actual create, rename, move, visibility, replay, scoped denial, audit and logout; actual Angular create/rename/move/visibility/confirmation/history/logout; read/extended regression; ten category read requests mean 0.059 s, max 0.064 s in disposable fixture (not load-test capacity or production SLA). Frontend CI 49952432562 on 683f30f passed all tests and production build, initial 173.04 kB, estimated transfer 49.45 kB. Core category write workflows accepted; final extra course cascade/direct receipt replay regression not yet fully verified; final infrastructure/live runs 49952432621/49952432684 remain acceptance gate.
