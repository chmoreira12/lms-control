# Batch and audit event design — v1 draft

Status: design candidate, not a frozen schema or implemented integration.

| Topic | Producer | Consumer | Key |
|---|---|---|---|
| lms.batch.item-requested.v1 | batch | academic | jobId:itemId |
| lms.batch.item-outcome.v1 | academic | batch | jobId:itemId |
| lms.audit.operation.v1 | identity, academic, batch | audit | operationId |

Each envelope has eventId, schemaVersion, eventType, occurredAt, correlationId, causationId (when applicable), and operation/job/item identifiers. Define strict JSON schemas and contract tests before implementation. Messages may carry opaque actor reference and target course/role IDs when necessary, never access tokens, credentials, raw spreadsheet data or unnecessary personal details. Use a short-lived, access-controlled internal reference/lookup for validated staged input; design service authentication and retention before implementing. Do not assume job submission authorizes later execution.

Batch accepts a validated import and records durable intent/outbox; academic consumes a command, authenticates service and checks the actor's current Moodle session/capability against the target before creating/identifying user and enrolling. Record per-step outcomes. On ambiguous timeout reconcile with authoritative Moodle lookup before retry. Batch projects outcomes and exposes progress; duplicates cannot increment counts twice. Proposed row outcomes include succeeded, validation rejected, forbidden, retryable, partially succeeded and unknown/reconciliation required. Persist attempts and explicit retries, bounded backoff and DLT; authorize replay and revalidate actor; never blind replay. Audit tracks attempts and outcomes without sensitive payloads. Topic-level ACLs, retention, partition sizing and DLT redaction are required before deployment.

Outbox and inbox cover local transaction boundaries only. Remote Moodle effects need durable operation journal and recovery; do not claim Kafka exactly-once solves remote writes.
