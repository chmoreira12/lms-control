# LMS Control

Centralized Moodle management platform built with Java, Spring Boot and Angular.

LMS Control provides a modern administrative interface for authorized Moodle managers. Moodle remains the authoritative source for academic data and permissions.

## Scope (v1)

- Integrated Moodle authentication and context-aware authorization.
- User search, creation, editing, suspension and reactivation.
- Course enrollment for new or existing users, including role selection.
- CSV/XLSX batch user creation and enrollment with validation, progress and recoverable partial failures.
- Course creation, duplication, editing and inspection; filters by name, category and year.
- Course visibility, dates, temporal status, participant counts and category hierarchy.
- Category management, operational dashboard and administrative audit.

Advanced reports, AI, notifications and multi-instance management are outside v1.

## Architecture

Four Spring Boot microservices (identity, academic, batch and audit), Spring Cloud Gateway, Angular, service-owned PostgreSQL databases, Apache Kafka and Moodle Web Services. A minimal local PHP plugin is a candidate for session integration and missing API operations. Docker Compose is the local baseline; Kubernetes and engineering/observability tooling follow incremental milestones. Redis remains optional. See [architecture](docs/architecture/overview.md), [stack](docs/architecture/technology-stack.md) and [ADR-0002](docs/adr/0002-microservices-kafka.md).

No direct writes to the Moodle database. All integration development starts against a disposable local Moodle with synthetic data.

## Development status

Phase 02 validated by [Infrastructure CI](https://github.com/chmoreira12/lms-control/actions/runs/49819231080). Phase 03 in progress: initial Academic Service, PostgreSQL/Flyway, restrictive security, health probes, Docker packaging and Backend CI committed; foundation [Backend CI](https://github.com/chmoreira12/lms-control/actions/runs/49820703017) passed. Phase 04 initial read-only Moodle integration accepted by [Moodle Integration CI](https://github.com/chmoreira12/lms-control/actions/runs/49823434750) (15/15 tests). Phase 03/05: Identity Service and reactive API Gateway foundations accepted by [Backend CI](https://github.com/chmoreira12/lms-control/actions/runs/49869267301). Phase 05 Moodle browser eligibility passed Infrastructure CI 49871586441; lab-only one-time PKCE grant issuance/redemption accepted by Infrastructure CI 49873056973. Java backchannel and internal PostgreSQL browser-bound login transactions passed CI 49875212664/49875212372. Moodle opaque session handles and Java live revalidation passed infrastructure/live integration CI 49877674401/49877569517. Container build recovery and full backend/live regression passed (49880209352/49880209404). Signed browser HTTP authorization passed live CI 49933049418. Build-once image promotion accepted (Backend CI 49934613352). Chromium navigation and private central session lifecycle accepted (49936005528/49936005755). Opt-in central session lifecycle accepted (49937465178/49937465039/49937465059). Fixed Gateway browser origin, scoped service credentials, live academic actor resolution and read-only access diagnostic committed; Gateway baseline accepted (49939787636/49939787980/49939266765). Phase 06 started: opt-in, Moodle-authorized category list/hierarchy projection, typed Academic API and live context-isolation tests accepted. Category writes, durable journal and receipt reconciliation, audit history and Angular forms committed; core live category write/Chromium CI passed (49951969671); expanded course cascade/receipt replay regression awaiting final acceptance. See [category read guide](docs/domains/categories-read.md). See [Gateway authentication guide](docs/security/gateway-auth.md). See [central session guide](docs/security/central-sessions.md). See [browser flow guide](docs/security/browser-flow.md). See [session revalidation guide](docs/security/session-revalidation.md). See [Identity exchange guide](docs/security/identity-exchange.md). See [identity and gateway guide](docs/deployment/identity-gateway.md) and [session bridge guide](docs/security/moodle-session-bridge.md). Central session issuance validated in direct disposable lab mode. Gateway mode and actor resolution validated. Read-only category API and Angular read workspace validated; opt-in category mutations now implemented, core Moodle/Chromium write workflows accepted; expanded regression pending. No course or user data routes yet. See [category write guide](docs/domains/categories-write.md). See [Academic Service guide](docs/deployment/academic-service.md) and [Moodle integration guide](docs/integrations/site-probe.md). First Angular category workspace committed; Frontend CI passed (49946110675). Same-origin UI deployment and real read-only Chromium integration accepted (49946286820). Category mutation UI and audit history passed core real Chromium integration (49951969671); expanded regression pending. See [frontend guide](docs/deployment/frontend.md). No academic mutations yet. See [local infrastructure guide](docs/deployment/local-infrastructure.md).

## Continue development in a new conversation

Start with [AGENTS.md](AGENTS.md), [handoff guide](docs/continuity/handoff.md) and [current state](docs/continuity/current-state.md). Inspect the latest main branch before making changes. The [roadmap](docs/roadmap.md) and [milestone history](docs/continuity/milestone-history.md) provide planning and historical context.

## Security

Never commit real user records, credentials, institution-specific endpoints or configuration. Deployment to any real environment requires authorization and compatibility/security validation.
