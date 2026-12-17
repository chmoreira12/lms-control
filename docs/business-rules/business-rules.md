# Business rules

| ID | Rule |
|---|---|
| BR-01 | Moodle is the source of truth for users, courses, roles, categories and enrollment. |
| BR-02 | No direct reads or writes to Moodle database by the external application. |
| BR-03 | A platform account is distinct from a course enrollment. |
| BR-04 | A manager's role name is not sufficient authorization: check capabilities and target context, including inherited permissions. |
| BR-05 | Role assignment is limited to roles the acting user can actually assign. |
| BR-06 | Existing account matching uses an explicitly configured stable identifier; ambiguous matches are rejected. |
| BR-07 | A create/enroll workflow can partially succeed. Record steps separately and reconcile before retry; no automatic deletion as compensation. |
| BR-08 | Course visibility, temporal status and actual access/enrollment availability are separate concepts. |
| BR-09 | Proposed year filter: calendar year of start date in configured institutional timezone; pending confirmation. |
| BR-10 | Proposed temporal status: scheduled before start, ongoing from start until end, ended at/after end; no end date is open-ended. Invalid or missing dates are reported, not invented. |
| BR-11 | Participant counts must define active enrollment, distinct users per role, inherited management roles and scope; multiple roles can overlap. Do not claim categories are mutually exclusive. |
| BR-12 | Duplication defaults to no user data and exposes supported copy options only. |
| BR-13 | Sensitive mutations require confirmation; every mutation attempt and outcome is auditable without secrets. |
| BR-14 | No destructive course/user deletion in v1 unless separately approved and designed. |
| BR-15 | Revalidate actor permissions for each batch operation, including resumed jobs; stop unauthorized work. |
| BR-16 | Duplicate events must not repeat completed operations or double-count job progress; reconcile uncertain Moodle outcomes before retry. |
| BR-17 | Asynchronous execution must not bypass Moodle session/capability checks or expand actor scope. |

Date/role/count semantics and institutional identity matching must be validated before implementation acceptance.

## Provisional lab category read policy (BR-04 / FR-13)
- Category management list includes only contexts where the actor has local/lmscontrol:accesscentral and moodle/category:manage; hidden categories additionally require moodle/category:viewhiddencategories. No administrator shortcut. Confirm this policy with the target institution.
- Only authorized parent references are returned. A category whose parent is outside scope is a root of the actor-visible projection, not a claim that it is a global root. No unauthorized ancestor names/IDs.
- Read-only pages ordered by category ID, not Moodle visual sort order; the hierarchy is represented by parentId. Optional mutations use a separate fixed command endpoint.

## Provisional lab category write policy (FR-13 / BR-04)
- No deletion. Creation requires actual parent capability (system for root); rename requires target capability. Name trimmed, nonempty, plain text up to 100 characters.
- Movement/visibility may change inherited context access and affect child categories/courses; require system-level central/category management plus authorized source, destination, descendants and course update/visibility capabilities. Root destination requires system capability; self/descendant moves and showing under hidden parent denied. Explicit confirmation in UI, server remains authority. Bounded scan denies overly large cascades. This conservative policy requires institutional confirmation.
- Same UUID+actor+canonical command is one operation; changed payload/actor conflicts. No uniqueness rule on names beyond Moodle's own behavior. Unknown status must be reconciled by receipt lookup; absence of a receipt never proves the mutation did not run. No automatic retry of writes. Native Moodle concurrent edits are not serialized by the plugin lock.
- Persist minimal actor/action/status/target/timestamps and Moodle target before/after; audit service and durable cross-domain events remain later phases.
