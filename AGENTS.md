# Development and handoff instructions

## Before changing anything
1. Read README.md, this file, docs/continuity/handoff.md and docs/continuity/current-state.md.
2. Inspect the current main branch, latest commits, relevant code and existing tests. The repository is the source of truth; do not rely on chat memory or stale handoff alone.
3. Read docs/roadmap.md, docs/continuity/milestone-history.md, relevant requirements, business rules, integration/security documents and ADRs.
4. Reconcile the checkpoint against actual code and test evidence; identify the next bounded implementation.

## Working agreement
- Communicate with the owner in Portuguese; code, identifiers and Conventional Commit messages in English. UI defaults to Portuguese.
- Implement coherent, independently reviewable commits by domain or technical milestone; do not squash, rewrite history, force-push or mix unrelated refactoring. The owner will study the project through its Git history: keep each commit focused on one responsibility, include relevant tests in that slice, and document what changed, why, how to validate it and which concepts it demonstrates. Separate infrastructure, security, integration and business-domain changes when practical; avoid artificially splitting a coherent change into one-file commits.
- Owner preference: aim to implement an entire bounded business domain in one coherent batch when safe rather than stopping after every small increment, but retain independently reviewable granular commits by responsibility, with relevant tests, no squashing and a clear study sequence. A green earlier pipeline does not certify later changes; preserve fail-closed activation gates and report actual evidence.
- Preserve existing work. Inspect branch HEAD and use non-forced updates; reconcile concurrent changes before retry.
- Use the owner-approved microservices/Kafka architecture in ADR-0002, with four services, Gateway, Java 21/Spring Boot, Angular, service-owned PostgreSQL and Moodle APIs. Follow docs/architecture/technology-stack.md; validate version compatibility at bootstrap. ADR-0001 is superseded.
- Implement validation, authorization, failure handling, tests and documentation alongside each feature. Prefer vertical slices. Keep service databases private, version event/API contracts, use outbox and idempotent consumers for durable events; do not blindly retry Moodle mutations. Keep the global Moodle load bounded.
- No direct Moodle database access. No real institutional data, URLs, credentials or production access in repository, tests or logs. Use isolated synthetic Moodle fixtures.
- Do not assume a manager can manage all contexts, role IDs are fixed, or API calls are available everywhere. Validate against the selected Moodle runtime.
- Never claim a test passed or a deployment succeeded without evidence; clearly report unrun tests and blockers.
- Use approved, narrowly scoped permissions, secure secret handling and explicit authorization for real environments.
- At the end of each significant milestone, update docs/continuity/current-state.md with completed work, commit reference, test evidence, outstanding decisions, commands and precise next step. Commit documentation separately or with the relevant domain. Reference the last implementation commit, not the checkpoint's own hash.
- Reports, AI, notifications and multi-instance management remain out of v1 until scope is changed by the owner.

## Handoff
A new conversation should open this repository, follow the reading order above, verify the current branch and continue the next documented implementation. Ask only for information that blocks safe progress; record unresolved institutional assumptions instead of guessing.

## Mandatory continuity protocol
- The phrase "Atualiza o contexto" means recover current GitHub state, compare the checkpoint, roadmap, latest commits and actual code/test evidence, and present the status and precise next action in Portuguese. Do not implement unrelated changes merely to synchronize context.
- When a new conversation is asked to continue, first recover context using the handoff guide; do not ask the owner to repeat information already available in the repository.
- After every significant implementation, keep the current-state checkpoint, roadmap and append-only milestone history consistent. Include file paths, commit SHA of the implementation, scope, evidence, commands, unfinished work, blockers and precise next action. Use the template in docs/continuity/checkpoint-template.md.
- Record owner-approved scope changes in requirements/rules and durable architectural changes in an ADR. Distinguish approved requirements from provisional technical proposals. Keep README status accurate.
- If a chat stops between milestones, the next chat must inspect commits after the last recorded implementation and recover incomplete work. Never mark a milestone complete based only on a plan or unverified assumption.
- If GitHub access, write permissions or test execution are unavailable, state the limitation; do not claim synchronization, commits, builds or tests happened.
