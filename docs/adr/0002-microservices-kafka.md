# ADR-0002 — Microservices and Kafka

Status: accepted architecture direction, 2026-12-16; detailed service and infrastructure choices are planning baselines pending validation. Supersedes ADR-0001's single-backend topology.

## Context
The owner explicitly selected microservices and requested technology alignment with the other projects. Batch import, independent scaling of workers, durable asynchronous processing and audit justify a distributed design; practicing production engineering is also an explicit project objective. Moodle remains the shared external dependency and ultimate throughput constraint.

## Decision
Start with four bounded services: identity-service, academic-service, batch-service and audit-service, plus API gateway and Angular. Use synchronous REST for interactive reads and immediate commands; Kafka for durable batch commands/outcomes and audit events. Keep academic user/course/category/enrollment modules together rather than separate CRUD services. Each service owns its operational PostgreSQL data and migrations; no cross-service database access. No separate Moodle database access. See architecture overview and event-contract design.

Use Java 21, Spring Boot, Maven, Angular, PostgreSQL, Kafka KRaft, and engineering practices aligned with Payment Engine. Exact additional dependency versions and infrastructure sizing require validation. Deliver Docker Compose first, Kubernetes later, CI and tests from bootstrap; Redis is optional.

## Alternatives
A modular monolith has lower operational cost but was not selected. Splitting each academic operation into its own service creates unnecessary coupling to Moodle; rejected for v1. Kafka for every interactive query adds latency and complexity; rejected.

## Consequences
Independent deployability and worker scaling, but distributed failures, duplicate delivery, authorization propagation, data retention, and operational complexity require explicit tests and controls. Use at-least-once delivery with outbox, inbox/deduplication and reconciliation; no end-to-end exactly-once claim across Moodle. Restrict Moodle calls through the academic boundary, apply bounded concurrency across replicas and fail closed for revoked permissions. Confirm institutional hosting/security before deployment.
