# Non-functional requirements

- Security: deny by default, least privilege, server-side authorization, TLS for production, CSRF protection for cookie sessions, no secrets in browser storage or Git.
- Privacy: minimize personal data; redact logs; define audit and upload retention before deployment; synthetic data only in development and public demonstrations.
- Reliability: bounded timeouts, bounded retries for transient safe operations, explicit unknown outcomes on ambiguous failures, reconciliation before mutation retries.
- Performance: pagination, bounded concurrency, configurable limits on import size and request rate; measure using synthetic workloads. Establish targets after the local baseline.
- Accessibility: keyboard navigation, visible focus, accessible forms and errors, responsive layout, clear loading/empty/error states.
- Maintainability: modular code, typed contracts, automated tests, migrations and documented decisions; Portuguese UI, English identifiers.
- Operations: structured redacted logs, health checks, metrics, rollback and backup procedures; no production rollout without approval.

- Distributed reliability: service-owned data, versioned contracts, durable outbox/inbox, idempotent consumers, bounded retries and DLT, reconcile ambiguous remote side effects; test broker outage, restarts and duplicate delivery. Enforce global Moodle concurrency limits; measure before scaling.
