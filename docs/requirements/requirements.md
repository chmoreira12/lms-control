# Functional requirements — v1

## Access
- FR-01: allow entry only to users with a valid Moodle session and authorized management access; no independent public registration.
- FR-02: authorize every read/write for the actor and target context, including background operations.

## Users and enrollment
- FR-03: search and inspect users by allowed identifiers; paginate results and minimize personal data.
- FR-04: create and edit users; optionally suspend/reactivate when permitted.
- FR-05: create an account without enrollment or create and enroll into a selected course in one workflow.
- FR-06: enroll existing users; select only roles the actor may assign in the target course.
- FR-07: import CSV/XLSX with preview, per-row validation, course and role selection, explicit confirmation, asynchronous progress and per-row outcome.
- FR-08: support retry of failed rows without duplicating users/enrollments; distinguish newly created and existing users. Never silently overwrite existing accounts.

## Courses
- FR-09: list, search by name, filter by category and year, combine filters and paginate.
- FR-10: create, edit and duplicate courses; duplication excludes user data by default. Require explicit confirmation and permission for supported copy options.
- FR-11: detail page with name, category, visibility, start/end dates, temporal status, days until start/end and role-based participant counts.
- FR-12: separate visibility from temporal status and enrollment availability; provide direct course link only to authorized users.

## Categories and dashboard
- FR-13: inspect category hierarchy, create/edit categories and move courses where permitted.
- FR-14: dashboard with authorized counts, upcoming starts and closures.
- FR-15: record audit events for administrative changes and batch outcomes.

Advanced reports, exports of advanced reports, multi-instance management, AI and notifications are deferred.

## Acceptance
Each domain requires working UI/API integration, permission-denied tests, validation, Moodle error handling, synthetic fixtures and documented manual acceptance scenarios. The MVP is not accepted until the actual target version and authentication configuration are validated.
