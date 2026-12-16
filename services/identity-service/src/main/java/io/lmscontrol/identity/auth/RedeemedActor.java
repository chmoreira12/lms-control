package io.lmscontrol.identity.auth;

public record RedeemedActor(long userId, Scope scope) {
    public enum Scope { SYSTEM, CATEGORY }

    public RedeemedActor {
        if (userId <= 0 || scope == null) {
            throw new IllegalArgumentException("Invalid redeemed actor");
        }
    }

    @Override
    public String toString() {
        return "RedeemedActor[redacted]";
    }
}
