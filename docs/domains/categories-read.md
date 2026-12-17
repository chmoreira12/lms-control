# Category read — first academic vertical slice

## Scope and evidence
Backend CI 49939787636 passed all four jobs, including verified images and network smoke; Moodle Integration CI 49939787980 passed all prior six Identity live tests (zero failures/errors/skips) and the Gateway HTTP/Chromium test, with the final log marker confirming authenticated browser routing, live resource actor resolution and negative boundaries. Infrastructure CI 49939266765 passed. Gateway lab baseline accepted.
FR-13 and BR-04. This is a read-only implementation, not complete phase 06. The first Angular category UI is implemented separately; category mutations and audit are now implemented separately in [category writes](categories-write.md). All functionality is restricted to disposable LMSLAB.

## Study commits
- 881daa7: Moodle category reader and authenticated fixed endpoint. Checks actual context capabilities and live opaque authority handle, returns authorized hierarchy projection.
- a23338a: Identity CategoryAuthority port, fixed Moodle adapter call and private Academic categories delegation. No raw Moodle handle or user-supplied actor ID crosses to Academic. Rechecks local session after read.
- f6e69fe: Academic category DTO, strict response parsing and shared GatewayRequest boundary. Unit tests for valid and malformed projections.
- 1bae70f: exact GET route through Gateway, separate opt-in read flag and Compose configuration.
- 53a0dd4: actual multi-service fixture tests for global/category managers, unauthorized cursors, role/capability changes, parent redaction, logout and default-deny regression.
- 0d8c029: ensure Moodle read flag is present at initial container creation and assert it before live tests.

## Flow and authorization
Gateway accepts GET /api/v1/categories only with auth/access/category flags enabled, strips untrusted actor and service headers and injects its dedicated Academic credential. Academic validates Gateway credential, accepts exactly one central session cookie and optional validated after parameter; invokes private POST /internal/v1/academic/categories with the scoped Academic-to-Identity credential. Identity resolves token, checks Moodle live, calls fixed POST /local/lmscontrol/categories.php with its private authority handle and rechecks the same central session before returning. No arbitrary Moodle function, user ID, URL or role is accepted. Moodle validates handle and live actor, evaluates each target context using Moodle's own capability APIs (doanything=false): local/lmscontrol:accesscentral + moodle/category:manage; hidden rows additionally require moodle/category:viewhiddencategories. A second handle check occurs before response. Moodle internal DML reads the category records; external Java services never access Moodle database. These are point-in-time checks; no distributed snapshot or guarantee against changes during/after the read.

Identity transports the specific authorized result, while Academic owns DTO, external API and strict structural validation. This intentionally avoids handing an unrestricted authority handle to another service. Review a narrow delegated assertion mechanism for additional domains rather than generalizing Identity into a generic academic proxy.

## Contract
GET /api/v1/categories or GET /api/v1/categories?after=ID. Optional after must be decimal 0..9999999999, no duplicated/unknown fields. Sorted by numeric ID, page size 50. Response:

```json
{
  "items": [
    {"id": 10, "parentId": null, "name": "Example category", "visible": true},
    {"id": 11, "parentId": 10, "name": "Example child", "visible": true}
  ],
  "nextAfter": null
}
```

IDs above are illustrative. A null parent means a root of the authorized projection, not necessarily a global root. Parent IDs are returned only if parent independently passes the same checks; may be on another page. Client must accumulate pages to build a nested tree, and render names as text (not HTML). nextAfter is the last returned authorized ID when more results exist; null when exhausted. Cursors must remain authorized; permission changes may invalidate them. No total count or unauthorized ancestor metadata. Scan budget 1000 candidates per call; fail closed (503) if exceeded. This provisional lab limit prevents unbounded read/scan but must be revisited with large category trees. No server-side search or Moodle sortorder yet. No caching. 400 invalid query, 403 missing/invalid session, denied context or direct untrusted request, 503 authority/transport/contract failure. No POST/PUT/PATCH/DELETE route.

## Local validation
In the disposable ignored .env, set LMS_CATEGORY_READ_ENABLED=true in addition to the independent lab credentials from docs/security/gateway-auth.md. Start/recreate Moodle before the auth overlay (existing lab only; fresh labs install/seed first):

```sh
docker compose up -d --build moodle
docker compose -f compose.yaml -f compose.apps.yaml -f compose.auth.yaml up -d --build --wait api-gateway
```

Login to Moodle then open http://localhost:18083/auth/lab/start, confirm consent, and navigate to http://localhost:18083/api/v1/categories. For tests, with Java21, Maven, Docker, Python/Playwright and synthetic seeded Moodle, use bash tests/containers/run_gateway_live.sh. The script checks that Moodle was created with the read flag. The test temporarily moves the synthetic manager role to a child context, temporarily prohibits category management, restores the fixture in finally, checks parent omission and denial after logout. Run only against disposable lab; not a general fixture repair or production tool. The baseline contains 15 named fixture categories plus any default Moodle category, so multi-page >50, hidden category visibility overrides, scan limit and scale still need expanded fixture acceptance.

## Validation status / next
Backend CI 49944034086, Infrastructure CI 49944123789 and Moodle Integration CI 49944123895 completed successfully. Verified actual category test marker for hierarchy, context isolation, live capability changes, parent redaction and logout, plus six Identity live tests (zero failures/errors/skips). Initial category read slice accepted in the disposable lab.
Extended test tests/containers/moodle_categories_extended.py adds 55 uniquely named synthetic pagination categories plus a hidden category beneath a dedicated pagination root using Moodle APIs. It verifies real >50 result paging and temporarily prohibits hidden-category visibility for the global manager role, restores that capability in finally and checks access again. Synthetic fixtures are retained in the disposable lab; never run against institutional data. The baseline category tests run before this increment. Scan-budget exhaustion and scale profiling remain pending. First Angular tree/search workspace and actual browser tests are described in [frontend guide](../deployment/frontend.md). Frontend CI 49946110675 on 857e6eb passed npm ci, 9/9 Vitest tests (3 files) and production Angular build (160.00 kB initial, 46.66 kB estimated transfer). Intermediate failures 49945570324/49945796748/49945929099/49946023948 were asynchronous test timing/teardown issues, superseded by the green run. Backend CI 49946023949 on 0e0424a and final Infrastructure CI 49946286900 / Moodle Integration CI 49946286820 on a4b4b6f were in progress at checkpoint. Later changes after the frontend run affect integration tests/CI only. No full new UI live acceptance claimed.

## Accepted read/UI baseline
Accepted baseline: Backend CI 49946023949, Frontend CI 49946110675, Infrastructure CI 49946286900 and Moodle Integration CI 49946286820 all completed successfully, including extended real category pagination/hidden capability and real Angular Chromium interaction.
The read contract remains unchanged; optional writes use a distinct operation endpoint, not arbitrary edits to this API. See categories-write.md.
