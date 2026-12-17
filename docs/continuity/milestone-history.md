# Milestone history

Append chronological entries after significant milestones; preserve prior entries. Record verified implementation commits and test evidence, not estimates of completion.

## 2026-12-16 — Phase 01: initial planning
- Scope and README: 191776c0c19919db06612086e2ba2b8a7e064e45.
- Requirements, architecture, rules and proposed integration/security: 6691a116181fdbec2609e98bd08d487fc8099a52.
- Roadmap, ADR and initial agent handoff: cd35b80a469f31bfac5cba607a9c2c0c989d9b42.
- Evidence: documentation files and main HEAD checked through GitHub; no application, build, runtime or tests.
- Next: phase 02, isolated Moodle environment.

## 2026-12-16 — Continuity reinforcement
- Owner explicitly requested structured documentation for new conversations.
- Added recovery guide, checkpoint template, append-only history and mandatory synchronization protocol; linked from README.
- No implementation or runtime validation in this milestone; phase 02 remains next.
- This entry is part of the documentation commit itself; locate it by message `docs(continuity): formalize context recovery and checkpoint protocol` rather than attempting a self-referential SHA.

## 2026-12-16 — Owner-approved architecture revision
- Owner explicitly chose microservices with Kafka and requested stack alignment with existing projects.
- ADR-0002 supersedes ADR-0001 topology. Four services and API Gateway, service-owned operational databases, synchronous REST and durable Kafka batch/audit flows.
- Stack reference verified from Payment Engine at 0d47796ad7196c71415864f9fe419ac491916c12 (Maven POM, Angular package.json, Compose). Additional compatibility remains unverified.
- Updated architecture, security, roadmap, handoff and checkpoint; draft event contracts added. No code or runtime tests. Phase 02 remains next.

## 2026-12-16 — Phase 02: PostgreSQL and Kafka configuration (partial)
- Owner reaffirmed focused domain commits for later study.
- 471b9ab867b2392d2ad77cd579fd11abe23a9a9e: isolated service databases, private credentials via environment, loopback host ports, named volumes and health checks.
- 6ce1f2efe179975b5cda3769255f0395b6d54e1c: Kafka KRaft broker, internal/host listeners, readiness check, explicit idempotent creation of draft topics and DLTs.
- Evidence: GitHub commits confirmed; Docker/Podman unavailable, so no runtime checks executed. See local infrastructure guide.
- Next: supported Moodle selection, Moodle DB/container, synthetic fixtures and Docker-capable validation. Phase 02 remains incomplete.

## 2026-12-16 — Phase 02: Moodle lab and validation workflow
- 4314961380b3a829db05979be51774b0d8ac506b: fix Compose interpolation by moving topic creation to mounted shell script.
- b1b132a6a8066b5c56cc0b7fdd1c60a3a4a1a3b2: Moodle 4.5.17/PHP 8.3/PostgreSQL lab, private network and explicit CLI install.
- 945da414cf876756eee6f554ea628080772eba5d: synthetic fixture script.
- e39e1929edc098afa6082aaec0044acbf0c11e05: align manual enrollment role checks with Moodle source and check per-course counts.
- c0f909b915c522362e0b0fb7c7600fc51f3099c9: infrastructure CI and smoke tests.
- Evidence: GitHub commits confirmed, official Moodle requirements/tag/CLI/manual enrollment source inspected; Docker unavailable locally; no run returned when queried for CI commit. No runtime pass claimed.
- Next: obtain Docker-capable CI evidence, correct failures and close phase 02 only when validated, then bootstrap academic-service.

## 2026-12-16 — Phase 02 acceptance and Phase 03 Academic Service foundation
- Infrastructure CI run 49819231080 passed every step at c0f909b915c522362e0b0fb7c7600fc51f3099c9; phase 02 accepted. Evidence: https://github.com/chmoreira12/lms-control/actions/runs/49819231080.
- 326de46cfaf29c3e56352e185a146de33a516453: Spring Boot bootstrap, fail-closed security and health probes.
- 6811ce0b8289c9567517346c9357ea78dd00fa89: academic-owned persistence configuration, first operation journal migration and PostgreSQL integration test.
- 8911edcfcdd3bfad31ca2a9e56ed93b3f0eb9ba2: independent container and application Compose overlay.
- 68b0fe635079bcfd73a45053fe891cd7d8ec5345: Maven/Testcontainers/JaCoCo/container CI.
- Backend CI run 49820703017 queued when checked; no backend acceptance claimed. Next: inspect/fix CI, then advance the Academic vertical slice; other services and API contract work remain pending.

## 2026-12-16 — Academic foundation acceptance and first Moodle adapter
- Backend CI 49820703017 completed success for 68b0fe635079bcfd73a45053fe891cd7d8ec5345; every job step passed. Academic foundation accepted, phase 03 still open.
- 998390b938c386fc05f7166b74eb9122757c7352: restricted local Moodle web service provisioner.
- 9a07bfafd666f80c700e83bcf104c7afc9c158a4: read-only RestClient adapter and isolated contract tests.
- 3b587400786ec21a1067816150c0a5c81f4492ef: live Moodle Integration CI host/container tests.
- New CI runs queued/in progress at checkpoint: 49821817701, 49821817599, 49821565199. No updated runtime results yet. See docs/integrations/site-probe.md.
- Next: verify CI; correct failures; proceed with actor/session security and remaining service foundations. No real institutional connection.

## 2026-12-16 — Moodle canonical-origin correction
- Infra 49821565199 and backend 49821817599 passed. Live 49821817701 failed only in Docker: 9/9 isolated HTTP tests and 3/3 host live tests passed; container tests 0/3, HTTP 303 observed.
- 2e14044aa9f4ef975cbfb85cadb4a3d5a1852b9c: canonical moodle.test:18080 URL, same Apache/host port, Docker DNS alias and host hosts mapping; align scripts and tests, keep redirect protection.
- 88fa7a5582afeb215aac2df3e8c96fece69bccad: correct a Dockerfile replacement-string syntax defect detected during review.
- Corrected infra 49823434854 and live 49823434750 in progress; backend 49823395203 in progress (same Java changes). Intermediate infra/live runs are superseded. No corrected runtime acceptance yet.
- Next: inspect the corrected runs, fix if needed, record results, then Identity/Gateway and actor authorization.

## 2026-12-16 — Canonical origin acceptance and Identity/Gateway foundations
- Corrected infra run 49823434854, backend 49823395203 and live 49823434750 completed success. Live logs: 9/9 contract, 3/3 host, 3/3 container, zero skipped or failed. Initial phase 04 accepted.
- 6c49ba39f803d2afaa32aa99f8f04fb2f16da52f: Identity Service foundation and owned PostgreSQL connectivity/security tests.
- 61999bb0a255fc078d282b30cd6ad0b6814a26b1: Spring Cloud 2025.1.2 reactive gateway, restricted health routing/security tests.
- 7a3370de9a26641de9012b9f59e3297c4b27c8f9: application Compose topology.
- e2a81f04b90c50856c3d393c7f6760fc6d922b5c: three-service Backend CI and network smoke.
- Evidence: latest expanded run 49869267301 queued when queried; no new build/runtime acceptance claimed. Actual manager authentication and authorization still pending. Next: validate matrix/network and design Moodle session bridge before protected routes.

## 2026-12-16 — Identity/Gateway acceptance and Moodle eligibility
- Backend CI 49869267301 passed all four jobs, including actual Docker application network. Academic, Identity and Gateway foundations accepted; phase 03 remains open.
- 050188322ae6164689586a423d693e9ec689cf9d: lab bridge threat model, dedicated Moodle capability and session-bound eligibility endpoint.
- b99dd3c0a418e568f150b1b5b239cf08f633328a: Compose named plugin context and real session/eligibility smoke tests, infrastructure/integration CI paths.
- New runs 49871586441 and 49871586408 queued when checked. No new plugin acceptance claimed. No central session or business API enabled. Next: validate eligibility, then secure one-time grant/session exchange and revocation.

## 2026-12-16 — Moodle eligibility accepted; one-time grant increment
- Infrastructure CI 49871586441 and Moodle Integration CI 49871586408 passed on b99dd3c. Real eligibility and read-only regressions accepted.
- c4b5b610ba9239411244b053b83ecd1cb9ec70fa: lab grant schema, SHA-256 code/session digests, S256 PKCE, 60-second expiry, lock-based redemption, originating Moodle session check and capability recheck.
- 3f2eecc97066c415ea7d4dea5a6d5b17becfdfdb: optional secret, Compose and live security tests (including concurrent redemption, logout and expiry).
- New 49873056973/49873056840 queued at checkpoint. No runtime grant evidence yet. No central session, Java callback or business route enabled.
- Next: validate final CI, then Java backchannel and browser transaction/state; ongoing revalidation and institutional SSO unresolved.

## 2026-12-16 — Grant acceptance and Java identity exchange
- Infrastructure CI 49873056973 and Moodle Integration CI 49873056840 passed on 3f2eecc; logs confirm PKCE, single use, concurrent single winner, logout and expiry.
- 4d11c560b47d3644c131fac8cdba70d924244cf9: Java backchannel adapter and HTTP contract tests.
- dd095199cad2ecf99e3d3b9183ae2a9c3872e4a2: owned PostgreSQL transaction migration and state/binding/PKCE atomic consume with tests.
- ae6a897fa2660f83b6ace505f8d9b6ed06bcc9b0: actual Moodle grant redemption driven by Java transactions, opt-in live test and CI.
- New runs 49875212664/49875212399/49875212372 queued; no new pass claimed. No HTTP callback or central session. Next: verify CI, then browser flow and ongoing revocation checks.

## 2026-12-16 — Java exchange accepted; live authority revalidation
- Backend 49875212664, infrastructure 49875212399 and live 49875212372 passed on ae6a897. IdentityMoodleLiveTest 2/2, zero skips. Intermediate backend failure superseded.
- 067c1f2302b9abd601df63d0ebb238b894bc0dd7: opaque handle schema, original Moodle session/capability revalidation and extended grant contract.
- d940490852b50af9e3a304f39112541cfde1837e: Java live authority port/adapter and negative checks; live valid/unknown handle tests.
- 2bcdeeecbff971df0df55901087b5a6347ad2674: actual logout, simulated persisted expiry and permission removal/restoration smoke.
- New backend 49877569605, live 49877569517, infrastructure 49877674401 queued/in progress when checked. No new acceptance claimed. Next: verify CI then real browser flow; central sessions/route enforcement pending.

## 2026-12-16 — Session revalidation evidence and container build recovery
- Infrastructure 49877674401 and live 49877569517 passed; exact logout, persisted expiry and capability revocation/restoration log markers verified; IdentityMoodleLiveTest 2/2, zero skips.
- Backend 49877569605 failed Gateway Docker build (Ubuntu security mirror index size mismatch during apt-get update, exit 100), not Maven tests. Academic/Identity jobs passed, Gateway tests passed, application-network skipped.
- 4fae55c3bee46f6af9a7df4cc64dd0d44e920dcb: bounded APT update/install retries across the three Java Dockerfiles with strict index update and existing integrity verification retained.
- New backend 49880209352 in progress and live 49880209404 queued at checkpoint. No new acceptance claimed. Browser flow deferred until complete backend regression passes.

## 2026-12-16 — Container recovery accepted; signed lab browser flow
- Backend CI 49880209352 and Moodle Integration CI 49880209404 passed on 4fae55c, including all three Java builds, container images and integrated application network. Infrastructure CI 49877674401 already passed live handle revocation.
- 178b623f33bdc64669291fbd9a93595db275901a: Moodle signature verification and explicit consent.
- 6bc7eff40f6b92594ec8e3ca4bc992de1b1eec0c: Identity signed start, fixed callback, binding cookie and live revalidation, opt-in GET routes.
- 46b05c4a9ccf49fddafad558fac23d180035d104: actual HTTP protocol test and CI.
- 26d7c0ade552ff96d2ffbe72ba581610a1432423: stale cookie replay and logout before callback.
- New runs 49933049338/49933049610/49933049418 queued at checkpoint. No new pass claimed. No central session/Gateway auth routing/business API. Next: verify CI then central session security and actual browser verification; institutional SSO remains unresolved.

## 2026-12-16 — HTTP browser flow accepted; CI artifact promotion and Chromium
- Infrastructure CI 49933049610 and Moodle Integration CI 49933049418 passed on 26d7c0a; IdentityBrowserLiveTest ran 1 test and IdentityMoodleLiveTest ran 2 tests, zero failures/errors/skips. Backend CI 49932965313 passed on 46b05c4; subsequent 49933049338 failed only during Academic Docker build because Maven Central returned HTTP 429 resolving the parent POM. All Maven tests passed, integrated application-network job skipped.
- 5da5573bed1ee00509e5e5219a05c8fce0eef418: package verified JAR once, compare embedded bytes, export/load same images and run network smoke without rebuild. Local source build preserved.
- ab4d9dbc9451a151ae84a8dcef12c6441abcf889: real Chromium SameSite test using pinned Playwright.
- 4ac4db63eb62d4679ebae7f06229fa9b3f61a9c9: explicit isolated context cleanup.
- New runs 49934613352/49934669480/49934669478 pending when queried. No new pass claimed. Next: verify CI and browser acceptance, then central sessions; no business route or central cookie yet.

## 2026-12-16 — Image promotion accepted; Chromium correction and private session lifecycle
- Backend CI 49934613352 passed all three matrix jobs and application-network job, including exact JAR comparison, image export/upload/download/load and Compose startup without rebuilding. Infrastructure CI 49934669480 passed. Moodle Integration CI 49934669478 failed only the Chromium method (4 Identity live tests, 1 failure, no skips; HTTP protocol and backchannel passed). Playwright/Chromium installation passed. Original diagnostic did not identify the navigation stage.
- 4c7f27527b89302ac14e9b25b7ce40cfb7f98802: narrow fixed callback origin CSP correction (plausible cause only).
- 32b5b59650dfd4a0a72d822c9c2b2ba822cd0d71: sanitized phase diagnostics and HTTP CSP assertion.
- e2a4507061ec120840d95f685389065fb36e9ac5: V2 private central session persistence, internal opaque token lifecycle/revalidation/local logout and six PostgreSQL tests; no HTTP activation.
- New backend 49936005755, live 49936005528 and infra 49935826307 pending when queried. No new pass claimed. Next: validate, then cookie/session/logout HTTP, remote revocation and internal auth. No protected academic routes.

## 2026-12-16 — Chromium and session foundation accepted; opt-in session HTTP and revocation
- Backend CI 49936005755 passed all four jobs; CentralSessionServiceTest ran 6/6 with no failures/errors/skips. Moodle Integration CI 49936005528 passed IdentityMoodleLiveTest 2/2 and IdentityBrowserLiveTest 2/2 (including Chromium), zero failures/errors/skips. Infrastructure CI 49935826307 passed. The narrow CSP correction and internal session foundation are accepted. Backend CI 49937083703 also passed the isolated remote revocation increment d25ae58; full live revocation and session HTTP acceptance are pending.
- d25ae58c96993becd021689c62e65f184cf195e6: remote handle revocation, authenticated backchannel, isolated and live tests.
- 2c46d198448ca8e958e023dc453c02dcd569b9c2: lab-only central cookie issuance/rotation, live status, CSRF-guarded local-first logout and tests.
- 95313d61d09c6af07f0e47d52cfa7efa1ff3b69e: HTTP and Chromium central lifecycle tests/CI.
- New 49937465178/49937465059/49937465039 pending when checked. No full new runtime pass claimed. Owner approved larger coherent batches with granular commits, recorded in AGENTS.md. Next: validate then Gateway/internal auth and target permission checks. No protected business route or institutional deployment.

## 2026-12-16 — Central sessions accepted; Gateway and internal actor resolution
- Backend CI 49937465178 passed all four jobs and CentralSessionServiceTest 8/8. Moodle Integration CI 49937465039 passed IdentityMoodleLiveTest 2/2, IdentityBrowserLiveTest 2/2 and CentralSessionLiveTest 2/2, with no failures/errors/skips. Infrastructure CI 49937465059 passed explicit authenticated handle revocation and regression. Direct lab central session lifecycle accepted.
- 287402300810b19673b980b8ff9225679574dc91: signed fixed Gateway callback audience and authenticated edge boundary.
- b4e2be116cfa5d75fe865b23008aac20cc4d9256: exact Gateway browser routes, sanitized headers, scoped credential.
- 9e9350fe9495aa6fa5e3d7627c74494aade50d5b: private Academic actor resolution in Identity.
- 0feb720621128c440ee5b4269a5d6a2f500a49f7: identity-only Academic access diagnostic, resource credential and Gateway route.
- 1df006c5c4c0fa7b029c4f00294791ffbde99614: optional Compose auth overlay and actual HTTP/Chromium live test.
- Backend 49939072813 failed Gateway compilation (Spring 7 HttpHeaders.keySet), other two services passed, network skipped. 718001fa4ad5d9e36f68b5643a20ccd90cb82fc6 fixes headerNames and inbound forwarded origin handling. New 49939391115/49939391133/49939266765 pending. No new acceptance claimed. Next verify then category context authorization, no academic records exposed.

## 2026-12-16 — Gateway YAML correction
- Backend CI 49939391115 confirmed Gateway compilation passed after the headerNames correction, but ApplicationContext failed in all 3 Gateway tests due to malformed application.yml. The string edits had inserted lms.gateway flags under spring.cloud.gateway and misplaced server.forward-headers-strategy. 5ae8b4e removed an invalid nested line but did not complete the fix; 5a78841 rewrote the entire YAML with proper hierarchy, lab flags under lms.gateway and forwarding strategy at root server. Intermediate runs superseded; no history rewriting.
- Final backend 49939787636 and live 49939787980 pending. Infrastructure 49939266765 pending. Next: verify final runs, not intermediate ones; no category data route until acceptance.

## 2026-12-16 — Gateway accepted; first category read vertical slice
- Backend CI 49939787636 passed all four jobs, including verified images and network smoke; Moodle Integration CI 49939787980 passed all prior six Identity live tests (zero failures/errors/skips) and the Gateway HTTP/Chromium test, with the final log marker confirming authenticated browser routing, live resource actor resolution and negative boundaries. Infrastructure CI 49939266765 passed. Gateway lab baseline accepted.
- 881daa7097f1f83a7009426f33c7bb5db4a106b4: Moodle authorized category projection.
- a23338ae3b18b8dfb9d2d6ab1cd5b5467d3b0d83: private Identity delegation; intermediate backend 49943613025 passed.
- f6e69feaa16bc940b4c8e18311220025b147d92e: typed Academic API and strict parser tests.
- 1bae70ff3fb3a8c681c866942b6aedc3f48cc38e: optional Gateway route and flags.
- 53a0dd445c9ab785accfa8d493eaa78742da15a3: live category context tests.
- 0d8c0294775d34dddd4df19620a929b0012fd5a6: Moodle flag passed at creation.
- New backend 49944034086, infrastructure 49944123789, live 49944123895 pending at checkpoint. No category pass claimed. Phase 06 started, no mutations or UI yet. Next verify then expanded read tests, first Angular tree and safe mutation design.

## 2026-12-16 — Category read accepted; Angular workspace and extended acceptance
- Backend CI 49944034086, Infrastructure CI 49944123789 and Moodle Integration CI 49944123895 completed successfully. Verified actual category test marker for hierarchy, context isolation, live capability changes, parent redaction and logout, plus six Identity live tests (zero failures/errors/skips). Initial category read slice accepted in the disposable lab.
- 2c030fc68e0556289ccbc5f448e90b4c32751f28 — Angular workspace, exact reference pins/lockfile, strict compiler, Frontend CI.
- 5f58d719423b9b1d604d8ce2958fbbb788deeedb — typed category API, bounded pagination, validated tree and tests.
- 9a19a21d54abc9ded3e3f4392b5e1de299c75631 — responsive Portuguese workspace, session states, search, hierarchy controls and UI tests.
- 84286f60a2bb14a09679badb6b7e3f2a7bf6ef33 — async pagination test synchronization and TestBed teardown.
- 0e0424a7c338b3125416262f416bd0efcb489160 — static frontend image, Nginx CSP, Gateway /ui/ route and optional UI overlay.
- 857e6eb7c2ed2c3ba2fcfe0c94cc9db66b9d8657 — UI test waits for actual asynchronous state.
- 1b50b7016bd475a17c7f6c469f4cef56dbbad62f — extended Moodle pagination and hidden-category tests.
- a4b4b6f2dc69a99b77ef6ad45871d810f2d643fb — real Angular Chromium E2E and integration CI.
- Frontend CI 49946110675 on 857e6eb passed npm ci, 9/9 Vitest tests (3 files) and production Angular build (160.00 kB initial, 46.66 kB estimated transfer). Intermediate failures 49945570324/49945796748/49945929099/49946023948 were asynchronous test timing/teardown issues, superseded by the green run. Backend CI 49946023949 on 0e0424a and final Infrastructure CI 49946286900 / Moodle Integration CI 49946286820 on a4b4b6f were in progress at checkpoint. Later changes after the frontend run affect integration tests/CI only. No full new UI live acceptance claimed.
- Next verify integrated markers and profile scan limits, then design auditable category mutations. No production claims.

## 2026-12-16 — Category read UI accepted; full category write batch
- Accepted baseline: Backend CI 49946023949, Frontend CI 49946110675, Infrastructure CI 49946286900 and Moodle Integration CI 49946286820 all completed successfully, including extended real category pagination/hidden capability and real Angular Chromium interaction.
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
- Backend CI 49951819362 completed successfully on 26e8927: all matrix builds, artifact promotion and application network smoke passed. CategoryCommandTest 2/2 and CategoryMutationServiceTest 5/5 passed (no failures/errors/skips); Academic suite 24 tests, 3 intentionally skipped live-only tests. Initial Identity compile failures on d14cf74 through 4ce8567 were corrected by 14b6798; Backend CI 49951639650 and Moodle Integration CI 49951639758 passed before write E2E activation. Frontend CI 49951540674 passed initial mutation UI; Infrastructure CI 49951969583 passed the fresh plugin schema and regression. Final test-only changes 683f30f require new Frontend CI 49952432562, Infrastructure CI 49952432621 and Moodle Integration CI 49952432684. At checkpoint these were in progress; no live write acceptance claimed.
- Provisional global-only cascade policy; no automatic replay, no deletion; Audit Service and production security remain later phases. Verify final CI before closing phase 06, then courses. Owner requests whole-domain batches with granular commits.

## 2026-12-16 — Core category write workflow accepted
- Moodle Integration CI 49951969671 on 5edef67 completed successfully. Logs explicitly confirmed actual create, rename, move, visibility, replay, scoped denial, audit and logout; actual Angular create/rename/move/visibility/confirmation/history/logout; read/extended regression; ten category read requests mean 0.059 s, max 0.064 s in disposable fixture (not load-test capacity or production SLA). Frontend CI 49952432562 on 683f30f passed all tests and production build, initial 173.04 kB, estimated transfer 49.45 kB. Core category write workflows accepted; final extra course cascade/direct receipt replay regression not yet fully verified; final infrastructure/live runs 49952432621/49952432684 remain acceptance gate.
