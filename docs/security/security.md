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

## Distributed boundaries (ADR-0002)
Gateway is not the only authorization boundary. Resource services must authenticate service calls and validate trusted actor context; never trust arbitrary forwarded identity headers. Identity owns session validation; academic verifies current Moodle capabilities and target context at execution, including each batch step. If current session/capability validation fails, fail closed; jobs cannot bypass logout/revocation. Use short-lived scoped credentials and explicit internal authentication; design key rotation and CSRF/session handling before implementation. Kafka producers/consumers need authenticated identities and topic ACLs in deployment. Messages and DLT must not contain credentials, raw uploads or unnecessary PII. Each service DB uses its own credentials and is not exposed through other services. Define retention, access and deletion of staged import data and audit logs. Test forged internal actor context, unauthorized topic access, duplicate and replayed commands, and revoked permissions during a batch.

## Temporary read-only integration probe
The disposable lab has an explicit CLI-only provisioner for a non-admin account with a dedicated REST capability and a single-function external-service allowlist. Tokens expire in one hour; reprovisioning revokes the previous tokens for that service and account. The Java adapter accepts no redirects, sends the token in the form body, rejects non-local HTTP, and suppresses upstream error details. The probe is not Moodle manager authentication, does not grant actor delegation, and must never be extended into an unrestricted service credential. All existing administrative HTTP routes remain denied. Host live validation passed (including invalid token and restricted function); Docker-network validation failed on canonical origin mismatch and is being rerun after the fix. Redirect refusal and the local-only HTTP policy remain unchanged; the local hostname is now moodle.test. Production TLS and actual authorization are still required.
