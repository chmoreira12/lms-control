package io.lmscontrol.identity.auth;

/** Must throw if current authorization cannot be confirmed. No positive cache. */
@FunctionalInterface
public interface SessionRevalidator {
    void verify(RedeemedActor actor);
}
