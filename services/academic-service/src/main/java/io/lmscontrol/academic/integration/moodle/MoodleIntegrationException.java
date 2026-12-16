package io.lmscontrol.academic.integration.moodle;

public final class MoodleIntegrationException extends RuntimeException {

    public enum Kind {
        AUTHORIZATION, REMOTE_REJECTED, HTTP_FAILURE, TRANSPORT_FAILURE, INVALID_RESPONSE
    }

    private final Kind kind;

    public MoodleIntegrationException(Kind kind) {
        super("Moodle integration failed: " + kind.name());
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
