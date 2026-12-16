# Checkpoint template

Replace placeholders with verified facts. Update current-state.md after each significant milestone; append a concise dated entry to milestone-history.md; update the roadmap only for accepted deliverables.

## Checkpoint
Date, branch, phase and state (planned / in progress / implemented but unverified / verified / blocked).

## Completed
- Scope and requirements addressed.
- Important files and interfaces.
- Implementation commit SHA(s); do not reference the checkpoint commit's own hash.

## Validation
| Check | Command or evidence link | Result |
|---|---|---|
| Example | exact command / CI run | passed / failed / not run |

Record failures, environment limitations, and manual/live integration evidence separately. Do not infer a pass.

## Execution
Prerequisites, setup/run/test commands, synthetic fixtures, non-secret configuration names and migration notes. Never include credentials or real data.

## Pending work and decisions
Unfinished tasks, known defects, blockers, provisional decisions, owner approvals required, and related ADRs.

## Next action
One bounded implementation, files/domains involved, acceptance criteria and dependencies. If a step is interrupted, record the safe restart point.

## Handoff integrity
Verify branch HEAD and relevant changes; reconcile roadmap, README, requirements, decisions and milestone history. Commit documentation without rewriting implementation history.
