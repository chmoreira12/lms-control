# Current state — 2026-12-16

## Checkpoint
Phases 01, 02 and initial phase 04 complete. Phase 03/05 in progress: Academic, Identity and Gateway foundations accepted by Backend CI; initial Moodle browser eligibility plugin validated; lab-only one-time grant issue/redeem accepted; Java backchannel and internal browser-bound login transactions validated; opaque Moodle session handles and Java live revalidation accepted, container regression recovered; signed lab browser HTTP flow validated; verified-image reuse accepted. Chromium correction and private session lifecycle accepted. Lab-only central session lifecycle accepted. Optional signed Gateway browser routing, authenticated private Academic actor resolution and identity-only diagnostic committed; Gateway compilation corrected, YAML hierarchy correction pending final validation. No target-context academic data routes, Angular frontend or batch/audit services yet. No connection to institutional Moodle.

## Completed and committed
- Planning, four-service/Kafka architecture (ADR-0002), scope, rules, security, stack and draft contracts.
- 471b9ab867b2392d2ad77cd579fd11abe23a9a9e — four isolated service PostgreSQL databases.
- 6ce1f2efe179975b5cda3769255f0395b6d54e1c — Kafka KRaft and draft topics/DLTs.
- 4314961380b3a829db05979be51774b0d8ac506b — fix Compose topic variable interpolation via mounted script.
- b1b132a6a8066b5c56cc0b7fdd1c60a3a4a1a3b2 — local Moodle 4.5.17 source tag, PHP 8.3 image, dedicated PostgreSQL and private DB network, CLI installer.
- 945da414cf876756eee6f554ea628080772eba5d — synthetic fixtures through Moodle APIs.
- e39e1929edc098afa6082aaec0044acbf0c11e05 — correct manual enrollment role verification (unprotected role assignments), fixture profile and per-course counts.
- c0f909b915c522362e0b0fb7c7600fc51f3099c9 — Docker-capable CI and smoke tests for Kafka topics, repeated seeding and authenticated manager/student sessions.

- 326de46cfaf29c3e56352e185a146de33a516453 — Academic Service Spring Boot 4.0.10, Java 21, Maven, restrictive security, Actuator probes and HTTP tests.
- 6811ce0b8289c9567517346c9357ea78dd00fa89 — academic PostgreSQL, Flyway operation journal migration, JPA config and Testcontainers test.
- 8911edcfcdd3bfad31ca2a9e56ed93b3f0eb9ba2 — Academic Service Dockerfile and compose.apps.yaml.
- 68b0fe635079bcfd73a45053fe891cd7d8ec5345 — Backend CI Maven verification, JaCoCo artifact and container readiness smoke check.

- 998390b938c386fc05f7166b74eb9122757c7352 — lab-only restricted web service, non-admin probe and expiring token.
- 9a07bfafd666f80c700e83bcf104c7afc9c158a4 — Spring RestClient/JDK transport, sanitized failures, opt-in bean, contract tests.
- 3b587400786ec21a1067816150c0a5c81f4492ef — live Moodle tests from host/container, invalid token and allowlist checks, integration workflow.

- 2e14044aa9f4ef975cbfb85cadb4a3d5a1852b9c — canonical moodle.test:18080 origin, host DNS entry in CI, Compose alias, aligned PHP config, CLI guards and Java/test URLs.
- 88fa7a5582afeb215aac2df3e8c96fece69bccad — fix Apache Dockerfile syntax caused by replacement-string interpolation in previous commit; preserve history.

- 6c49ba39f803d2afaa32aa99f8f04fb2f16da52f — Identity Service bootstrap, owned PostgreSQL connection, health/security tests, container build; no session schema yet.
- 61999bb0a255fc078d282b30cd6ad0b6814a26b1 — reactive Spring Cloud Gateway 2025.1.2 BOM, explicit GET health routes, deny by default and routing/header-stripping tests.
- 7a3370de9a26641de9012b9f59e3297c4b27c8f9 — application Compose wiring for three services.
- e2a81f04b90c50856c3d393c7f6760fc6d922b5c — Backend CI matrix and full application network smoke.

- 050188322ae6164689586a423d693e9ec689cf9d — ADR-0003 session bridge design and local_lmscontrol capability eligibility endpoint.
- b99dd3c0a418e568f150b1b5b239cf08f633328a — named Docker plugin build context, real Moodle eligibility smoke tests and CI path coverage.

- c4b5b610ba9239411244b053b83ecd1cb9ec70fa — Moodle XMLDB grant schema/upgrade, S256 challenge, 60-second hashed grants, single-use lock, authenticated lab redemption and original-session/capability checks.
- 3f2eecc97066c415ea7d4dea5a6d5b17becfdfdb — optional Compose secret, disposable CI credentials and real grant security smoke scenarios.

- 4d11c560b47d3644c131fac8cdba70d924244cf9 — Identity GrantRedeemer port, restricted Moodle REST adapter, sanitized errors and HTTP tests.
- dd095199cad2ecf99e3d3b9183ae2a9c3872e4a2 — Flyway V1 pending login transactions, state/binding digests, PKCE, 3-minute expiry, atomic PostgreSQL consume and concurrency tests.
- ae6a897fa2660f83b6ace505f8d9b6ed06bcc9b0 — opt-in Java live exchange against actual Moodle browser sessions with test helper and CI.

- 067c1f2302b9abd601df63d0ebb238b894bc0dd7 — plugin schema v2026121602, opaque handle and live session/capability validation; synchronized Java redemption response.
- d940490852b50af9e3a304f39112541cfde1837e — Java SessionRevalidator port/adapter, fail-closed response checks and live integration assertions.
- 2bcdeeecbff971df0df55901087b5a6347ad2674 — live Moodle handle tests for logout, simulated persisted expiry and synthetic capability removal/restoration.

- 4fae55c3bee46f6af9a7df4cc64dd0d44e920dcb — bounded APT update/install retries across all three Java Dockerfiles, preserving integrity and failing on exhaustion.

- 178b623f33bdc64669291fbd9a93595db275901a — Moodle signed authorization request and explicit browser consent.
- 6bc7eff40f6b92594ec8e3ca4bc992de1b1eec0c — Java opt-in lab HTTP initiation, HMAC signature, binding cookie, fixed callback and immediate authority revalidation.
- 46b05c4a9ccf49fddafad558fac23d180035d104 — live HTTP protocol tests and workflow, disabled default routes.
- 26d7c0ade552ff96d2ffbe72ba581610a1432423 — stale binding replay and logout-before-callback tests.

- 5da5573bed1ee00509e5e5219a05c8fce0eef418 — build-once CI packaging, exact JAR comparison, per-service image artifacts, CI Compose overlay with no rebuild/pull for app images.
- ab4d9dbc9451a151ae84a8dcef12c6441abcf889 — pinned Playwright Chromium live test for real SameSite navigation, manager scopes and student denial.
- 4ac4db63eb62d4679ebae7f06229fa9b3f61a9c9 — explicit browser context teardown.

- 4c7f27527b89302ac14e9b25b7ce40cfb7f98802 — allow fixed Identity lab origin in Moodle consent form-action CSP; plausible Chromium failure cause, not confirmed.
- 32b5b59650dfd4a0a72d822c9c2b2ba822cd0d71 — sanitized Chromium phase diagnostics and HTTP CSP assertion.
- e2a4507061ec120840d95f685389065fb36e9ac5 — Flyway V2 private central sessions, package-private internal lifecycle with live revalidation/local logout, six PostgreSQL tests; no route or bean activation.

- d25ae58c96993becd021689c62e65f184cf195e6 — authenticated idempotent Moodle handle revocation, Java port/adapter and tests.
- 2c46d198448ca8e958e023dc453c02dcd569b9c2 — opt-in session activation, cookie rotation, session lookup, CSRF-guarded local-first remote logout and additional PostgreSQL tests.
- 95313d61d09c6af07f0e47d52cfa7efa1ff3b69e — live HTTP and Chromium central-session tests, separate JVM and CI wiring.

- 287402300810b19673b980b8ff9225679574dc91 — signed Gateway callback audience and Identity edge boundary.
- b4e2be116cfa5d75fe865b23008aac20cc4d9256 — exact Gateway browser routes and header sanitation.
- 9e9350fe9495aa6fa5e3d7627c74494aade50d5b — private authenticated Academic actor resolution at Identity.
- 0feb720621128c440ee5b4269a5d6a2f500a49f7 — Academic access diagnostic and Gateway route.
- 1df006c5c4c0fa7b029c4f00294791ffbde99614 — optional auth Compose overlay, live HTTP/Chromium test and CI.
- 718001fa4ad5d9e36f68b5643a20ccd90cb82fc6 — Spring 7 headerNames compatibility fix and forwarded-origin handling.

- 5ae8b4e414f17b38af4ed9b6cee05b0f3ade8d33 — intermediate incomplete YAML repair.
- 5a788411d48030bebc0e168c41d1feb14279511a — explicit full Gateway YAML rewrite with correct flags and forwarding configuration.

Last implementation: 5a788411d48030bebc0e168c41d1feb14279511a. Verify main HEAD when resuming.

## Validation
- Infrastructure CI [run 49819231080](https://github.com/chmoreira12/lms-control/actions/runs/49819231080), commit c0f909b915c522362e0b0fb7c7600fc51f3099c9: completed success; all job steps verified, including PostgreSQL/Kafka start, topics, Moodle installation, repeated fixture seeding and authenticated sessions. Phase 02 accepted.
- Backend CI [run 49820703017](https://github.com/chmoreira12/lms-control/actions/runs/49820703017), commit 68b0fe635079bcfd73a45053fe891cd7d8ec5345: completed success; all job steps verified (Maven tests, actual PostgreSQL, JaCoCo, container build and readiness/denied route). Academic foundation accepted; phase 03 as a whole remains open.
- Infrastructure CI 49821565199 and Backend CI 49821817599 completed success. Moodle Integration CI 49821817701 completed failure: 9/9 contract tests and 3/3 host live tests passed; 0/3 container live tests passed (HTTP 303 / HTTP_FAILURE). Canonical origin mismatch is the diagnosed hypothesis; fix pending verification.
- Corrected Infrastructure CI 49823434854, Moodle Integration CI 49823434750 and Backend CI 49823395203 all completed success. Live log confirms 9+3+3 tests, no failures/errors/skips; fixtures and login smoke passed. Phase 04 initial read-only integration accepted; previous intermediate failures superseded.
- Expanded [Backend CI 49869267301](https://github.com/chmoreira12/lms-control/actions/runs/49869267301) completed success on e2a81f04: Academic, Identity, Gateway matrix jobs and integrated application-network smoke all passed. Spring Cloud BOM and runtime verified. Intermediate run 49869159289 failed but is superseded by green matrix/network acceptance.
- Infrastructure CI 49871586441 and Moodle Integration CI 49871586408 completed success at b99dd3c; verified plugin installation, real eligibility scenarios and read-only host/container regression.
- Infrastructure CI 49873056973 and Moodle Integration CI 49873056840 completed success at 3f2eecc; checked grant logs confirm PKCE, service authentication, single use, exactly one concurrent success, exact originating session logout and expiry. Read-only regressions passed.
- Backend CI 49875212664, Infrastructure CI 49875212399 and Moodle Integration CI 49875212372 completed success on ae6a897; checked IdentityMoodleLiveTest logs show 2 tests, 0 failures/errors/skips. Intermediate 49875110287 failure superseded by final green run.
- Infrastructure CI 49877674401 and Moodle Integration CI 49877569517 completed success. Verified log markers for exact originating-session logout, persisted expiry, capability removal and nonreactivation; IdentityMoodleLiveTest ran 2/2 with no skips/failures/errors.
- Backend CI 49877569605 failed: Academic and Identity jobs passed; Gateway Maven tests and JaCoCo passed, image build failed at apt-get update due to Ubuntu security mirror index unexpected size (1379881 != 1379882), exit 100. Application-network job skipped. Do not claim full backend acceptance.
- Backend CI 49880209352 and Moodle Integration CI 49880209404 passed on 4fae55c, including all three Java builds, container images and integrated application network. Infrastructure CI 49877674401 already passed live handle revocation.
- Infrastructure CI 49933049610 and Moodle Integration CI 49933049418 passed on 26d7c0a; IdentityBrowserLiveTest ran 1 test and IdentityMoodleLiveTest ran 2 tests, zero failures/errors/skips. Backend CI 49932965313 passed on 46b05c4; subsequent 49933049338 failed only during Academic Docker build because Maven Central returned HTTP 429 resolving the parent POM. All Maven tests passed, integrated application-network job skipped.
- Backend CI 49934613352 passed all three matrix jobs and application-network job, including exact JAR comparison, image export/upload/download/load and Compose startup without rebuilding. Infrastructure CI 49934669480 passed. Moodle Integration CI 49934669478 failed only the Chromium method (4 Identity live tests, 1 failure, no skips; HTTP protocol and backchannel passed). Playwright/Chromium installation passed. Original diagnostic did not identify the navigation stage.
- Backend CI 49936005755 passed all four jobs; CentralSessionServiceTest ran 6/6 with no failures/errors/skips. Moodle Integration CI 49936005528 passed IdentityMoodleLiveTest 2/2 and IdentityBrowserLiveTest 2/2 (including Chromium), zero failures/errors/skips. Infrastructure CI 49935826307 passed. The narrow CSP correction and internal session foundation are accepted. Backend CI 49937083703 also passed the isolated remote revocation increment d25ae58; full live revocation and session HTTP acceptance are pending.
- Backend CI 49937465178 passed all four jobs and CentralSessionServiceTest 8/8. Moodle Integration CI 49937465039 passed IdentityMoodleLiveTest 2/2, IdentityBrowserLiveTest 2/2 and CentralSessionLiveTest 2/2, with no failures/errors/skips. Infrastructure CI 49937465059 passed explicit authenticated handle revocation and regression. Direct lab central session lifecycle accepted.
- Backend CI 49939072813 on 0feb720: Identity/Academic passed, Gateway compile failed at HttpHeaders.keySet (Spring 7); network job skipped. Correction 718001f uses headerNames and disables inbound forwarded origin handling. New [Backend CI 49939391115](https://github.com/chmoreira12/lms-control/actions/runs/49939391115) and [Moodle Integration CI 49939391133](https://github.com/chmoreira12/lms-control/actions/runs/49939391133) queued; [Infrastructure CI 49939266765](https://github.com/chmoreira12/lms-control/actions/runs/49939266765) on 1df006c in progress. No new Gateway live acceptance claimed.
- Backend CI 49939391115 confirmed Gateway compilation passed after the headerNames correction, but ApplicationContext failed in all 3 Gateway tests due to malformed application.yml. The string edits had inserted lms.gateway flags under spring.cloud.gateway and misplaced server.forward-headers-strategy. 5ae8b4e removed an invalid nested line but did not complete the fix; 5a78841 rewrote the entire YAML with proper hierarchy, lab flags under lms.gateway and forwarding strategy at root server. Intermediate runs superseded; no history rewriting.
- Final [Backend CI 49939787636](https://github.com/chmoreira12/lms-control/actions/runs/49939787636) queued, [Moodle Integration CI 49939787980](https://github.com/chmoreira12/lms-control/actions/runs/49939787980) in progress on 5a78841; Infrastructure CI 49939266765 in progress when checked. No new Gateway runtime acceptance claimed. Older runs do not certify final changes.
- Commands: see docs/deployment/academic-service.md and docs/deployment/local-infrastructure.md.

## Next action
1. Inspect HEAD and final corrected runs 49939787636/49939787980/49939266765. Verify backend matrix/network, old direct live regressions and new actual Gateway/Identity/Academic container HTTP and Chromium test (tests/containers/moodle_gateway_flow.py). If failed, use sanitized stage and actual logs, correct by domain. Read docs/security/gateway-auth.md. Existing Moodle upgrade still unverified.
2. After green, design narrow delegated Moodle actor authorization at target execution (no arbitrary actor headers, scope alone insufficient); add category list/tree read-only slice with actual system/category isolation and permission/revocation tests. Keep academic mutations disabled until operation-specific checks, durable audit and idempotency. Establish Spring authenticated principal/filter for domain routes as appropriate; diagnostic is not full security principal.
3. Continue larger coherent batches with granular commits; phase 03/05 remain open, 06 first category slice next. No institutional access.

## Open decisions/blockers
- Actual target Moodle version, SSO/authentication, permissions, plugin policy, API allowlist, custom fields/roles and identity matching unknown. Lab bridge design is provisional; administrator shortcut disabled for central eligibility, manager archetype receives capability by default; confirm target policy. Category eligibility currently scans contexts until a grant is found; profile scale before deployment. Lab grant endpoints disabled by default, HTTP local only; production TLS, privacy/cleanup, rotation and rate limiting pending. Java stores a short-lived plaintext PKCE verifier in the owned DB; production encryption/retention and scheduled cleanup pending. Handle TTL provisionally 900 seconds; no renewal. Explicit lab logout/revoke implemented; no protected academic-route enforcement or durable remote revoke retry yet. Scope check is not target authorization. Browser flow opt-in and direct loopback HTTP; Secure cookie/TLS, browser-engine SameSite correction passed; central session HTTP/Chromium lifecycle accepted; Gateway integrated validation pending. Query-log redaction pending. Authority handle stored raw in owned DB, production encryption and retention unresolved.
- Local Moodle 4.5.17 validated for lab only; PHP image minor tag is not digest-pinned. Validate patches, target version and deployment security before deployment. Cron not yet configured; fixture dates are relative to first seeding.
- Year filter and role counting semantics provisional. Hosting, privacy retention, production service authentication (lab scoped secrets committed), event schemas, staged input access and global Moodle request limit pending.
- Local Moodle canonical URL is now http://moodle.test:18080. Host users need a hosts entry; Docker uses the alias and same port. The revised routing passed live integration CI.
- Public repository: no internal data or deployment details; private visibility recommended before institutional-specific work.

## Continuity resources
Read AGENTS.md, docs/continuity/handoff.md, docs/continuity/milestone-history.md and docs/roadmap.md. Update checkpoint, roadmap and milestone history after significant implementation; do not conflate configuration with runtime evidence.
