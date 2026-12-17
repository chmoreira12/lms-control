# Category management — writes, journal, audit and reconciliation

## Acceptance
Accepted baseline: Backend CI 49946023949, Frontend CI 49946110675, Infrastructure CI 49946286900 and Moodle Integration CI 49946286820 all completed successfully, including extended real category pagination/hidden capability and real Angular Chromium interaction.
Backend CI 49951819362 completed successfully on 26e8927: all matrix builds, artifact promotion and application network smoke passed. CategoryCommandTest 2/2 and CategoryMutationServiceTest 5/5 passed (no failures/errors/skips); Academic suite 24 tests, 3 intentionally skipped live-only tests. Initial Identity compile failures on d14cf74 through 4ce8567 were corrected by 14b6798; Backend CI 49951639650 and Moodle Integration CI 49951639758 passed before write E2E activation. Frontend CI 49951540674 passed initial mutation UI; Infrastructure CI 49951969583 passed the fresh plugin schema and regression. Final test-only changes 683f30f require new Frontend CI 49952432562, Infrastructure CI 49952432621 and Moodle Integration CI 49952432684. At checkpoint these were in progress; no live write acceptance claimed.

## Study order (granular commits)
- 3ff05f8b0310da9c60e645d476674a34f7ac19ef — XMLDB install/upgrade v2026121603 and fixed PHP operation command contract.
- c2b2024099ba2ef81c1995047affc79865f51b69 — Moodle create/rename/move/visibility via core APIs, capability checks, lock, transaction and audit receipt.
- d14cf74bc6393b17da2d916fc2095ce49fcc4459 — Identity narrow mutation and receipt delegation.
- 82dceed0e9bd797576f8ad738fc9d7bdc03fef17 — Academic V2 journal, command validation/canonical hash and persistent reservation.
- 466cec81c13a1f97afda295c561a6caa37aa656c — Academic orchestration, local actor-owned history and receipt reconciliation API.
- 4ce856747e17558bda8783312617ce5a3bfd6322 — Gateway exact read/write route, CSRF guard and opt-in flags.
- 3f6f0b7cb654bdd69dfd4c2ab2cd0153083817bf — Angular forms, explicit confirmation, history and receipt lookup.
- 14b6798f68bd6a9f55d65413b71913f52d16f53d — simplify Identity matcher after compilation failure.
- 26e8927f961d36b4c26c0a1d01009c97ec81a1c7 — PostgreSQL concurrent/recovery tests and OpenAPI specification.
- 5edef67e06c60ef5ff887de594d37aa6d5d032a8 — real Moodle and Angular mutation E2E workflow.
- 683f30f871a0947e7a00d1935831be02bcd2fc4c — course cascade permission/visibility, Moodle receipt replay and frontend no-replay tests.

## Functional scope
Create root/subcategories, edit category name, move category, hide/show category; existing read hierarchy, local search and pagination. No delete. Move courses belongs to course domain. No description/idnumber editing in this increment (not requested in the original category contract). All operations target actual Moodle 4.5 lab data. No institutional access.

## Authorization and concurrency
Moodle validates original live session handle, effective central access and category management capability in the actual target context with administrator bypass disabled, plus hidden-category access where applicable. Root creation uses system context. Scoped managers may create under authorized parents and rename authorized categories. Movement and visibility changes can cascade through contexts, subcategories and courses, so provisional policy requires system-level central/category management **and** target/subtree checks, course update/visibility capability, and old/new parent permissions for moves. Reject self/descendant cycles and showing under hidden parent. Bound cascade checks to 1,000 categories and 1,000 courses. This is a conservative policy, not a claim about institutional requirements. Moodle core_course_category::create/update performs actual changes and native events (see https://raw.githubusercontent.com/moodle/moodle/MOODLE_405_STABLE/course/classes/category.php); core APIs themselves do not enforce all access checks. Actor is set to the actual authenticated Moodle user, never administrator. Moodle plugin global lock serializes its own category writes only; native Moodle/admin changes can race. No distributed snapshot, no optimistic version check; independent field commands and confirmation reduce accidental overwrites. Production concurrency/scale policy remains pending.

## Idempotency and failure semantics
Academic V2 extends academic_operation with canonical command hash, resulting category ID and actor-created index. Before dispatch it inserts PENDING using a unique UUID key (also correlation ID). The same actor/key/hash returns the existing result or performs a read-only receipt lookup. Other actor or payload conflicts; no raw token/authority handle is persisted. Local terminal states immutable; UNKNOWN/PENDING can transition only using receipt evidence. One dispatcher per reserved UUID, no automatic replay after crash, timeout or ambiguous reply, even if no receipt yet. Distinct UUIDs represent different requests; Moodle permits duplicate names, not a business uniqueness constraint. An abandoned reservation may remain UNKNOWN until authorized manual investigation. Do not repeat as a new UUID until independently confirmed. No compensation/delete. Local-first persistence and remote receipt are not one distributed transaction.

Identity keeps handle private and exposes fixed Academic operation transport, verifies session before and after, refuses ambiguous replies. Moodle plugin v2026121603 adds local_lmscontrol_catop (fresh install/upgrade), unique operation key, actor, command hash, action, terminal result, target ID, timestamps and target before/after snapshots. Mutation and success receipt share a delegated Moodle DB transaction; rejection receipt recorded for explicit permission/rule denial. No external direct Moodle database access. Unknown remote outcomes never trigger an automatic write. Moodle native events plus target snapshots are a minimal audit trail, not yet a centrally consolidated Audit Service. Cascading descendants/courses are not individually snapshotted by this receipt. Local user sees only their last 50 operations or known own key. Before/after target snapshots are stored privately in Moodle, not returned to browser. Audit Service/Kafka/outbox/retention are later roadmap phases. No production privacy/retention/scale guarantees yet.

## API
See [OpenAPI 3.0.3 contract](../api/categories.openapi.yaml); static specification, no running Swagger UI dependency. GET /api/v1/categories unchanged. POST /api/v1/categories/operations consumes JSON, exact Origin http://localhost:18083 and X-LMS-CSRF: category-write, fixed action:
- CREATE: operationId, action, parentId (0 = root), name.
- RENAME: operationId, action, categoryId, name.
- MOVE: operationId, action, categoryId, parentId.
- VISIBILITY: operationId, action, categoryId, visible (boolean).

No unknown fields or user/role IDs. GET /api/v1/categories/operations: last 50 own operations. GET /api/v1/categories/operations?operationId=UUID: look up/confirm receipt; no mutation replay. Terminal 200 with SUCCEEDED or REJECTED, 202 for UNKNOWN/PENDING, 400 invalid, 403 session/CSRF denied, 409 key conflict, 404 unknown/unowned lookup, 503 before dispatch if authority unavailable. Generic errors sanitized. Gateways inject scoped service credentials and strip untrusted identity headers. No production TLS/SSO, workload auth, global Moodle traffic limit, rate limiting or generic Spring principal added by this slice. All new routes disabled by default.

## Run in existing disposable lab
Set LMS_CATEGORY_READ_ENABLED=true and LMS_CATEGORY_WRITE_ENABLED=true in ignored .env (with existing independent credentials), rebuild Moodle and apply plugin upgrade **before** running app overlay. Fresh labs use install/seed. Never apply to institutional Moodle.

```sh
docker compose up -d --build moodle
docker compose exec -T -u www-data moodle php admin/cli/upgrade.php --non-interactive
docker compose -f compose.yaml -f compose.apps.yaml -f compose.auth.yaml -f compose.ui.yaml up -d --build --wait api-gateway
```

Login to Moodle as synthetic manager, open http://localhost:18083/ui/, consent. Angular shows forms only when own-history route available; scoped manager sees create and rename; global manager also sees move/visibility. Confirmation checkbox mandatory, no auto retry, refresh reads Moodle again. On ambiguity use Consultar resultado/history. Forms are inline, not modal; mobile responsive CSS. Read-only mode retained when flag false. Existing-install upgrade must still be validated separately.

## Tests and next action
```sh
cd services/academic-service
mvn -B -ntp -Dtest=CategoryCommandTest,CategoryMutationServiceTest test
cd ../../frontend
npm ci --no-audit --no-fund
npm test
npm run build
```

Fresh disposable lab with write/read flags present at Moodle creation, all dependencies and Playwright installed: LMS_UI_TEST=true bash tests/containers/run_gateway_live.sh (from root). Live tests modify named synthetic fixture categories and create synthetic course; do not rerun on non-disposable data, original baseline scoped branch count assumes fresh fixtures. Tests include actual create/rename/move/visibility, role isolation and CSRF, replay/conflict, actor-owned history, before/after audit, course cascade permission and visibility, concurrent Moodle receipt replay, logout and four Angular form actions. Ten-request read smoke reports mean/max, not a production load test. 
- [Backend CI](https://github.com/chmoreira12/lms-control/actions/runs/49951819362) passed.
- [Frontend CI](https://github.com/chmoreira12/lms-control/actions/runs/49952432562), [Infrastructure CI](https://github.com/chmoreira12/lms-control/actions/runs/49952432621), [Moodle Integration CI](https://github.com/chmoreira12/lms-control/actions/runs/49952432684) final new test runs in progress at checkpoint. Confirm actual log markers "Category authority:", "Category writes:", "Category read smoke:", "Category UI writes:". Do not close phase 06 before green. If failed, inspect exact stage and fix by responsibility. Existing upgrade and large-tree/performance/production hardening remain cross-cutting acceptance tasks; Audit Service remains phase 12. Once accepted, move directly to complete course domain in a coherent batch with granular commits, reuse journal patterns without blindly copying Moodle API assumptions.

## Core real write acceptance
Moodle Integration CI 49951969671 on 5edef67 completed successfully. Logs explicitly confirmed actual create, rename, move, visibility, replay, scoped denial, audit and logout; actual Angular create/rename/move/visibility/confirmation/history/logout; read/extended regression; ten category read requests mean 0.059 s, max 0.064 s in disposable fixture (not load-test capacity or production SLA). Frontend CI 49952432562 on 683f30f passed all tests and production build, initial 173.04 kB, estimated transfer 49.45 kB. Core category write workflows accepted; final extra course cascade/direct receipt replay regression not yet fully verified; final infrastructure/live runs 49952432621/49952432684 remain acceptance gate.
