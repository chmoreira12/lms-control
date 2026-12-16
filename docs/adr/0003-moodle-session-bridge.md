# ADR-0003 — Moodle-backed browser session bridge (lab design)

Status: proposed implementation direction for the disposable Moodle 4.5 lab; not approved for institutional deployment. Existing institutional SSO and plugin policy remain unknown. ADR-0002 is unchanged.

## Decision and boundaries
Moodle is the identity and authorization authority. Prefer an existing supported institutional OIDC/SAML mechanism if it can meet live session and capability checks. For the isolated lab, introduce local_lmscontrol incrementally. First prove that a real Moodle browser session has an explicitly granted central-access capability at system or category context. No user-supplied identity, raw Moodle cookie transfer, service probe token or password collection by LMS Control. A role archetype supplies only the initial capability default; actual authorization uses Moodle capability evaluation. The site-admin shortcut is disabled for this specific eligibility check unless the capability is explicitly assigned; confirm institutional policy before release.

## Proposed later flow (not implemented)
1. Browser initiates login at the Gateway/Identity boundary. Identity creates a short-lived transaction, cryptographically random state and PKCE S256 verifier, binds them to an HttpOnly browser cookie and configured client/redirect URI. Store hashes of random transaction/code identifiers where possible.
2. Redirect only to the configured Moodle origin. Moodle requires real session, explicit consent/POST with Moodle sesskey, and live central-access capability. Issue an opaque one-time grant tied to the initiating challenge, fixed client and redirect URI; no personal data or Moodle token in URLs. Browser returns only code/state, with no-store and no-referrer policy, immediately redirected to a clean URL after exchange.
3. Identity validates transaction cookie and state before authenticated server-side redemption over TLS (mTLS or scoped service credential, separately provisioned). Moodle atomically consumes the grant, verifies PKCE/client/redirect and rechecks current session and capability. Fail closed on replay, expiration, revoked session or unavailable authority. Never send Moodle session cookie to other services.
4. Identity establishes a newly rotated opaque session cookie, HttpOnly/Secure/SameSite, stores only a digest of the central session identifier and a server-side revocation handle; bounded lifetime no later than the Moodle session, explicit CSRF protection on writes. No central session issued if live Moodle validation cannot be implemented. Use Moodle-supported session APIs, not direct external SQL.
5. Gateway/resource services authenticate internal calls; validate central session and current Moodle actor/capability before each protected action, including batch. No trust in incoming actor headers. Recheck target context and operation-specific capability separately; entry eligibility is not global authorization. Logout invalidates central session; revoked/expired Moodle sessions fail closed at next protected action.

## Threat model and acceptance
| Threat | Required control/test |
|---|---|
| Anonymous, student or teacher enters central | Moodle session and capability checks, no role-name shortcut |
| Manager operates outside category | Moodle target capability check for each operation, inherited context tests |
| Login CSRF, code injection or replay | POST sesskey, browser transaction binding, state, PKCE, atomic consume, expiry, negative concurrency tests |
| Open redirect | exact configured client/redirect allowlist, no request-controlled redirect |
| Stolen token or cookie | TLS, scoped credentials, no raw secret logging, rotation, no-referrer, bounded expiry |
| Forged identity between services | authenticated service transport, server-derived actor, reject spoofed headers |
| Logout, revocation or Moodle failure | live revalidation, fail closed, no cached positive authorization |
| Session fixation / CSRF | new session identifier after exchange, secure cookie and CSRF validation |

The first increment is eligibility only, with no grant, token, session or redirect. All Java administrative paths stay denied. Next implement and test one-time grant persistence and redemption only after verifying Moodle session/revocation APIs. Production SSO decision requires actual target configuration and authorization.

## Implementation checkpoint 2026-12-16
Eligibility passed live Moodle CI. A lab-only JSON grant increment now exists: issue with actual browser session/sesskey/S256, redeem using separately configured secret and verifier, digest storage, 60-second expiry and Moodle lock-based single consumption. Original session is checked using the Moodle public session manager; no raw cookie transferred. This is not the proposed complete browser flow: there is no Java transaction/state, redirect or callback, no central session, no continuous revalidation endpoint, no production TLS. The fixed single lab consumer is selected by its dedicated secret rather than accepting client/redirect parameters. Do not expose it to real networks. The session_exists API explicitly has simplified timeout evaluation and does not execute auth hooks (see source below); evaluate institution-specific SSO before any central session release. Reference: https://raw.githubusercontent.com/moodle/moodle/v4.5.17/lib/classes/session/manager.php ; https://moodledev.io/docs/4.5/apis/core/lock . Grant acceptance passed Infrastructure CI 49873056973 (including concurrency, logout and expiry) and read-only regression 49873056840.

## Java exchange checkpoint
Identity now has an internal backchannel adapter and a PostgreSQL login transaction with independent random state, browser binding and S256 verifier, 3-minute expiry and atomic consumption. This does not implement the actual browser redirect/cookie or central session flow. The live test supplies the Java-generated challenge to a test-only Python Moodle browser helper. No route, callback or session is enabled. Java exchange CI passed (49875212664/49875212372).

## Live authority checkpoint
The opaque handle protocol is now implemented in the lab plugin and Java adapter. Absolute 15-minute maximum, no renewal, backchannel only; verify original Moodle session and live entry eligibility on each validation. Java rejects changed actor/scope/expiry and all authority failures. No protected HTTP route invokes it yet, no central session or browser callback exists. Scope classification is not authorization of a target. This does not prove institutional SSO revocation. CI accepted (49877674401/49877569517; container regression recovered in 49880209352/49880209404); see docs/security/session-revalidation.md.

## Lab browser protocol checkpoint
A separate opt-in direct Identity loopback HTTP flow implements fixed origin and callback, server-signed state/challenge/expiry with domain-separated HMAC, Moodle consent POST with sesskey, host-only HttpOnly SameSite=Lax binding cookie and callback consumption with immediate live revalidation. Success/failure redirect to clean, public test-result pages, which are not evidence of an authenticated session. No central session, Gateway auth route or business route yet. The same lab secret signs requests and authenticates the backchannel; production must separate credentials and evaluate standard institutional SSO/TLS. Callback code/state appear in URLs transiently; production needs explicit log redaction and actual browser tests. Python HTTP protocol tests do not establish SameSite behavior in a browser engine. HTTP protocol CI 49933049418 passed. Chromium SameSite navigation coverage is committed and pending runtime verification; see docs/security/browser-flow.md. Central session issuance remains disabled.
