# Architecture overview — microservices

Current decision: [ADR-0002](../adr/0002-microservices-kafka.md). Stack: [technology-stack.md](technology-stack.md). Event design: [batch-events-v1.md](../event-contracts/batch-events-v1.md).

## Topology
```mermaid
flowchart TD
  UI[Angular] --> GW[API Gateway]
  GW --> ID[Identity service]
  GW --> AC[Academic service]
  GW --> BA[Batch service]
  GW --> AU[Audit service]
  ID --> MO[Moodle session / optional plugin]
  AC --> MO
  AC --> ID
  BA --> ID
  BA --> K[Kafka]
  K --> AC
  AC --> K
  K --> BA
  K --> AU
  ID --> IDDB[(Identity DB)]
  AC --> ACDB[(Academic operations DB)]
  BA --> BADB[(Batch DB)]
  AU --> AUDB[(Audit DB)]
  MO --> MDB[(Moodle DB)]
```

| Component | Responsibility | Owned operational data |
|---|---|---|
| api-gateway | routing, edge security, request limits; no business rules | none required |
| identity-service | Moodle session bridge, session validation/revocation, actor context | sessions and authorization metadata as necessary |
| academic-service | users, courses, categories, enrollment, Moodle adapter, dashboard queries | operation journal, idempotency/inbox, outbox; not academic master data |
| batch-service | import preview, job and row state, scheduling, progress, retry orchestration | jobs, items, minimized staged input, outbox/inbox |
| audit-service | restricted audit queries and durable event consumption | audit events and deduplication |
| frontend | Angular administrative interface | no secrets |
| moodle-plugin | candidate narrow PHP bridge where needed | Moodle-managed only |

Moodle is authoritative. Identity uses only authentication-related Moodle integration; academic owns academic API mutations. PostgreSQL logical databases and credentials are private to services (one local instance is possible, separate DB containers preferred for isolation). No cross-service SQL joins.

## Communication
REST for interactive searches, details, filters and immediate operations. Gateway and resource services validate identity; academic rechecks Moodle actor capability and target context. Batch returns HTTP 202 with job ID after durable acceptance; UI polls status initially, SSE optional. Kafka carries versioned commands/outcomes/audit with explicit keys, event IDs and correlation; no passwords, tokens or raw spreadsheets in topics. Batch/academic maintain durable state; outbox publication and inbox deduplication, retry with bounds, DLT and reconciliation. Moodle remote side effects cannot be committed atomically with local DB; record intent and uncertain outcomes, verify before reissuing. Never automatically delete created users after enrollment failure.

Bound total Moodle request concurrency across replicas; use timeouts, backoff, circuit breaking when needed, and centralized admission controls. Do not assume Kafka partitions or independent scaling make Moodle faster. Audit events include attempts and outcomes, are access-controlled, and do not claim complete capture until failure scenarios are tested.

## Monorepo
```text
services/
  api-gateway/
  identity-service/
  academic-service/
  batch-service/
  audit-service/
frontend/
moodle-plugin/local/lmscontrol/
infrastructure/
docs/
tests/
.github/workflows/
compose.yaml
```

Each service is independently buildable/deployable (Maven pom, Dockerfile, owned migrations). Within services use package-by-feature and application/domain/adapter boundaries where valuable. No shared JPA entities or shared business library coupling deployments. Version contracts; use synthetic data and live disposable Moodle for acceptance. Deliver vertical slices, not all services as empty shells.

## Gateway authentication increment (lab)
The direct central session lifecycle is validated. Optional signed Gateway callback audience and narrowly scoped credential-authenticated calls now connect Gateway, Identity and Academic. Academic resolves the browser session against Identity, which checks Moodle live; the only new Academic route is an identity-only diagnostic. No target authorization or data access yet. See [gateway-auth](../security/gateway-auth.md). New CI pending.

Gateway acceptance is recorded in docs/security/gateway-auth.md. First category read slice uses a fixed, operation-specific authority transport through Identity to avoid distributing raw Moodle handles. Academic owns the typed category projection/API contract; Moodle decides actual category access. Identity is not a generic academic-data proxy or data owner. Future domains must review whether a narrow delegated assertion protocol is preferable to adding more operation transports. See docs/domains/categories-read.md.

## Initial frontend slice
The category read baseline passed live CI. Angular standalone workspace consumes the same-origin Gateway session/category APIs, builds a validated in-memory hierarchy and provides a Portuguese read-only interface. Optional static Nginx container is internal, not independently published; Gateway exposes only /ui/** GET when explicit UI/auth/access/category flags are enabled, strips browser credentials before forwarding static requests and removes upstream Set-Cookie. No frontend secrets or persistent token storage. Runtime acceptance pending. See docs/deployment/frontend.md.

## Category operation journal and receipt boundary
Academic owns local intent and actor-scoped audit projection. Identity owns authority handle and fixed delegated transport. Moodle owns the actual mutation and a receipt in the same delegated DB transaction. An unknown result is reconciled through a dedicated read of the receipt, not retried. No cross-service DB access or generic mutation proxy. This synchronous slice prepares reusable journal semantics; Kafka outbox/Audit Service and global request limits remain future work. See docs/domains/categories-write.md.
