package io.lmscontrol.identity.auth;

/** Revokes only the opaque authority handle, not the Moodle browser session. */
@FunctionalInterface
public interface SessionRevoker {
    void revoke(String handle);
}
