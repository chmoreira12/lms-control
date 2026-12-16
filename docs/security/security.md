# Security design (proposed; not implemented)

## Authentication
Only managers with a live Moodle login and explicitly authorized central-access capability may enter. Candidate integration: a Moodle local plugin verifies login and permissions, initiates a short-lived single-use authorization code, and Spring Boot exchanges it via authenticated server-to-server communication. Bind the exchange to the intended client and initiating browser (state/nonce), allowlist exact redirect URIs, protect against replay, and never pass a Moodle API token through a browser URL. Keep session cookies Secure, HttpOnly and appropriately SameSite; apply CSRF protection and session rotation.

Validate actual Moodle session lifetime, logout and revocation mechanism before selecting the protocol. A central session must not outlive the authorized Moodle session; fail closed when the required session/permission verification is unavailable. Evaluate existing SSO first. Do not implement bespoke authentication without threat modeling and tests.

## Authorization
Moodle checks actor capabilities in the correct context for every operation. Prefer actor-scoped credentials or a narrow plugin endpoint that validates the real actor; never expose an unrestricted service token or trust user-provided actor IDs. Check permission for listing, viewing, modifying, enrolling, assigning roles, duplicating and batch work. Recheck on asynchronous execution; deny stale or revoked access. Central UI restrictions are not security controls.

## Data and operations
Use TLS, secret management, least privilege, input validation, safe file parsing and size limits. Redact tokens/passwords/personal data in errors and logs. Audit actor, action, target identifiers, timestamp, outcome and correlation ID; restrict audit access and set retention before deployment. No real institutional information in public Git or local fixtures. No connection to a production Moodle without explicit authorization.

Required negative tests: expired/logged-out sessions, replayed code, forged identity, cross-category access, disallowed role assignment, revoked batch permissions, CSRF and secret leakage.

Reference: https://moodledev.io/general/development/policies/security/unauthorised-access
