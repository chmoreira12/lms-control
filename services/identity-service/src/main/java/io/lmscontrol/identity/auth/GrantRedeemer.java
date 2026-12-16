package io.lmscontrol.identity.auth;

/** Server-side port. A redeemed actor is not an authenticated central session. */
@FunctionalInterface
public interface GrantRedeemer {
    RedeemedActor redeem(String code, String verifier);
}
