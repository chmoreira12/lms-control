package io.lmscontrol.identity.auth;

import java.time.Instant;

/** Internal authority reference; never serialize directly to the browser. */
public record RedeemedActor(long userId, Scope scope, String handle, Instant expiresAt) {
    public enum Scope { SYSTEM, CATEGORY }

    public RedeemedActor {
        if (userId <= 0 || scope == null || handle == null || !handle.matches("[a-f0-9]{64}")
                || expiresAt == null) {
            throw new IllegalArgumentException("Invalid redeemed actor");
        }
    }

    @Override
    public String toString() {
        return "RedeemedActor[redacted]";
    }
}
