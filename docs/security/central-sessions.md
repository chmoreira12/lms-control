# Private central session lifecycle — foundation

## Scope
Implementation-only internal foundation; no central session is currently issued to a browser. CentralSessionService is package-private and deliberately not a Spring bean, and no controller invokes it. Current callback still redirects to public test markers. Gateway and all administrative routes remain denied. Browser acceptance must precede activation.

## Persistence and lifecycle
- Flyway V2 creates service-owned PostgreSQL central_session: SHA-256 token digest primary key, positive actor ID, scope SYSTEM/CATEGORY, unique opaque authority handle, authority expiry, creation/expiry and expiry index. Constraint enforces central expiry no later than authority expiry.
- Issue accepts only a server-derived RedeemedActor from a completed grant exchange, verifies authority via SessionRevalidator, generates a fresh 256-bit opaque random token, stores only digest of that token, expires at min(now + 15 minutes, Moodle handle expiry). Duplicate active authority handle is denied atomically. No renewal.
- Authenticate validates token format, looks up only active row, calls Moodle authority each time (no positive cache), deletes row on INVALID_GRANT, fails closed on service failure, and rechecks local state after the network round trip. Point-in-time authorization is not a guarantee against races after the check; business operations must recheck permissions at execution.
- Logout is an idempotent local deletion. The raw browser token is not persisted or returned in toString. The opaque Moodle authority handle must be available for the future backchannel; currently stored in raw form in the private Identity database. Encryption, rotation, cleanup, privacy and access controls for production are unresolved. Expired rows are removed opportunistically at issuance.
- No remote handle revocation or Moodle logout is implemented by local logout. Only the verified one-time callback may eventually issue sessions; a previously redeemed actor must not be reused after logout. Unique active handle is not a permanent tombstone. No cookie, CSRF protection for logout, HTTP session API or authentication principal is implemented here.

## Tests
CentralSessionServiceTest uses PostgreSQL 17.6 Testcontainers and a controlled authority verifier. Six tests cover digest storage/expiry/revalidation, bounded lifetime, outage/revocation, idempotent logout, logout during revalidation and denied issuance. Run in services/identity-service with Java 21, Maven, Docker:

```sh
mvn -B -ntp -Dtest=CentralSessionServiceTest test
```

This is not a live central-session HTTP test. New [Backend CI](https://github.com/chmoreira12/lms-control/actions/runs/49936005755) pending; no test pass claimed. [Live browser CI](https://github.com/chmoreira12/lms-control/actions/runs/49936005528) pending with separate CSP fix.

## Next
After successful actual browser navigation and internal lifecycle tests, wire the callback to a session service behind explicit lab flags; issue rotated HttpOnly cookie, add session lookup and POST logout with CSRF/Origin protection, clear cookie on invalidation, and prove with actual Moodle/browser tests. Add authenticated explicit remote handle revocation and internal service identity before exposing business routes. Production TLS, Secure cookie, institutional SSO, rate limits and log redaction still required.
