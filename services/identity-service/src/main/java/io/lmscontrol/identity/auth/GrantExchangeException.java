package io.lmscontrol.identity.auth;

public final class GrantExchangeException extends RuntimeException {
    public enum Kind { INVALID_GRANT, SERVICE_DENIED, UNAVAILABLE, INVALID_RESPONSE }

    private final Kind kind;

    public GrantExchangeException(Kind kind) {
        super("Grant exchange failed: " + kind);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
