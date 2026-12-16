# ADR-0001 — Modular monolith and Moodle authority

Status: superseded by [ADR-0002](0002-microservices-kafka.md) on 2026-12-16. Retained as historical context. Moodle authority and the prohibition on direct database integration remain valid.

## Decision
Use a single Spring Boot application with domain boundaries and a separate Angular UI in a monorepo. Keep Moodle as the authoritative academic system. Persist only necessary operational metadata in separate PostgreSQL. Integrate via supported Moodle APIs and a minimal local plugin only if required.

## Alternatives
- All-PHP Moodle plugin: closer native integration, but less aligned with the desired Java stack and independent UI.
- Microservices from day one: more operational overhead and distributed failure modes without demonstrated need.
- Direct database integration: bypasses Moodle API contracts and permission checks; rejected.

## Consequences
A small deployment footprint and easier testing; extra care required for session bridging, authorization, remote API availability and partial failures. Kafka, Redis and Kubernetes are optional later decisions. Revisit if real measurements or deployment constraints warrant.
