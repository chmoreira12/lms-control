package io.lmscontrol.identity.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

import static io.lmscontrol.identity.auth.GrantExchangeException.Kind.INVALID_GRANT;

/**
 * Internal session lifecycle. Activated by explicit lab configuration only.
 */
public final class CentralSessionService {
    private static final Duration MAX_LIFETIME = Duration.ofMinutes(15);
    private final CentralSessionStore store;
    private final SessionRevalidator revalidator;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    CentralSessionService(CentralSessionStore store, SessionRevalidator revalidator, Clock clock) {
        this.store = store;
        this.revalidator = revalidator;
        this.clock = clock;
    }

    public record IssuedSession(String token, Instant expiresAt) {
        @Override public String toString() { return "IssuedSession[redacted]"; }
    }

    /** The supplied actor must originate from a completed server-side grant exchange. */
    public IssuedSession issue(RedeemedActor actor) {
        if (actor == null || !actor.expiresAt().isAfter(clock.instant())) {
            throw denied();
        }
        revalidator.verify(actor);
        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        Instant limit = now.plus(MAX_LIFETIME);
        Instant expiry = (actor.expiresAt().isBefore(limit) ? actor.expiresAt() : limit)
                .truncatedTo(ChronoUnit.MICROS);
        if (!expiry.isAfter(now)) throw denied();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        // Unique authority handle rejects multiple simultaneous sessions from the same grant.
        if (!store.insert(digest(token), actor, now, expiry)) throw denied();
        return new IssuedSession(token, expiry);
    }

    /** Point-in-time verification only; future business calls still check target capabilities. */
    public RedeemedActor authenticate(String token) {
        if (!valid(token)) throw denied();
        String hash = digest(token);
        var actor = store.findActive(hash, clock.instant()).orElseThrow(CentralSessionService::denied);
        try {
            revalidator.verify(actor);
        } catch (GrantExchangeException ex) {
            if (ex.kind() == INVALID_GRANT) store.delete(hash);
            throw ex;
        }
        // Logout or expiry may have occurred during the network round trip.
        var current = store.findActive(hash, clock.instant()).orElseThrow(CentralSessionService::denied);
        if (!current.equals(actor)) throw denied();
        return current;
    }

    /** Idempotent local revocation for internal tests. */
    void logout(String token) {
        if (valid(token)) store.delete(digest(token));
    }

    /** Delete locally first; never restore access if the remote authority is unavailable. */
    public void revoke(String token, SessionRevoker revoker) {
        if (valid(token)) store.removeAndReturnHandle(digest(token)).ifPresent(revoker::revoke);
    }

    private static boolean valid(String token) {
        return token != null && token.matches("[A-Za-z0-9_-]{43}");
    }

    private static GrantExchangeException denied() {
        return new GrantExchangeException(INVALID_GRANT);
    }

    private static String digest(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
