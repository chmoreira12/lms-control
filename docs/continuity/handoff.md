# Handoff guide — resume in a new conversation

## Purpose and owner expectations
LMS Control is a real integration-oriented Moodle administrative platform, not just a generic CRUD or mock demo. The owner wants to simplify Moodle management for authorized managers and study the implementation later through coherent commits. Work directly in the repository when authorized and tools permit. Keep communication in Portuguese, code/identifiers/commit messages in English, UI in Portuguese. Use synthetic data only.

## Product context
The initial user request covers individual user search, editing and creation (with or without course enrollment), batch registration and enrollment with course and role selection; course creation, duplication, editing, detailed inspection (visibility, dates, temporal countdown, role counts, category), search and filters by category/name/year, and category management. Advanced reports are explicitly postponed. Access requires a logged-in Moodle user with authorized management privileges. Extra scope proposed in requirements remains subject to owner review; avoid expanding v1 without approval.

## Recovery sequence
1. Open https://github.com/chmoreira12/lms-control using the authorized GitHub connection; verify repository, default branch and current HEAD. Do not use stale snapshots as truth.
2. Read README.md, AGENTS.md and this guide.
3. Read current-state.md and milestone-history.md; compare the recorded implementation commit to actual branch history. Inspect subsequent commits, changed files, relevant tests and CI results. Identify interrupted work, if any.
4. Read docs/roadmap.md, requirements, business rules, architecture, security, integration and relevant ADRs. Distinguish facts, owner requirements and provisional decisions.
5. Summarize in Portuguese: current HEAD, completed work, current phase, validation evidence, blockers, next bounded implementation. Do not repeat questions already answered.
6. If asked to continue development, implement the next appropriate slice, validate where possible, commit by responsibility, then update the checkpoint, roadmap, history and other affected docs. If asked only to synchronize context, report state; do not start unrelated implementation.

## Invariants
Moodle remains authoritative; no direct database access. Follow ADR-0002 (owner-approved microservices + Kafka; supersedes ADR-0001). Four service boundaries, API Gateway, service-owned PostgreSQL, stack aligned with Payment Engine; see architecture and technology-stack documents. No cross-service DB access. Use durable events with outbox/inbox and Moodle reconciliation; bound total request concurrency. Real Moodle integration must first be proven against a disposable local instance; mocks alone do not prove interoperability. Restrict manager permissions by capabilities and context. Never commit secrets or institutional data. No production access without authorization. Preserve Git history, no force-push or squash.

## Resume prompt (Portuguese)
> Vamos continuar o LMS Control: https://github.com/chmoreira12/lms-control. Acesse o repositório pelo GitHub, leia AGENTS.md e docs/continuity/handoff.md, siga a sequência de recuperação, confira o código e os commits atuais, atualize o contexto e prossiga com a próxima implementação pendente. Preserve os padrões e commits por domínio e atualize a documentação de continuidade ao final.

## Limitations
A new conversation needs repository access and applicable tools. A checkpoint does not guarantee access, restore hidden chat history or prove that tests ran. If access fails, report it and request only the missing access or information required. Never invent evidence.
