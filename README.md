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

A modular Spring Boot backend (Java 21), Angular frontend, PostgreSQL for operational metadata, and Moodle Web Services. A minimal Moodle local PHP plugin is a candidate for secure session integration and missing API operations. Redis, Kafka and Kubernetes are optional, justified by measurable needs rather than mandatory dependencies.

No direct writes to the Moodle database. All integration development starts against a disposable local Moodle with synthetic data.

## Development status

Planning only. No runnable application or tested Moodle integration yet.

## Continue development in a new conversation

Start with [AGENTS.md](AGENTS.md), [handoff guide](docs/continuity/handoff.md) and [current state](docs/continuity/current-state.md). Inspect the latest main branch before making changes. The [roadmap](docs/roadmap.md) and [milestone history](docs/continuity/milestone-history.md) provide planning and historical context.

## Security

Never commit real user records, credentials, institution-specific endpoints or configuration. Deployment to any real environment requires authorization and compatibility/security validation.
