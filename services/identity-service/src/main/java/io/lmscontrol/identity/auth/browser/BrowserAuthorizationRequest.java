package io.lmscontrol.identity.auth.browser;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Fixed lab authorization origin and callback. No untrusted redirect destinations. */
final class BrowserAuthorizationRequest {
    private final String secret;

    BrowserAuthorizationRequest(String secret) {
        if (secret == null || !secret.matches("[a-f0-9]{64}")) {
            throw new IllegalArgumentException("Invalid lab browser bridge configuration");
        }
        this.secret = secret;
    }

    URI authorize(String state, String challenge, Instant expiry, boolean gateway) {
        String seconds = Long.toString(expiry.getEpochSecond());
        String message = "lmscontrol-browser-v1\n" + state + "\n" + challenge + "\n" + seconds;
        if (gateway) message += "\nedge=gateway";
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.US_ASCII), "HmacSHA256"));
            String signature = HexFormat.of().formatHex(mac.doFinal(message.getBytes(StandardCharsets.US_ASCII)));
            return URI.create("http://moodle.test:18080/local/lmscontrol/authorize.php?state=" + state
                    + "&challenge=" + challenge + "&expires=" + seconds + "&signature=" + signature
                    + (gateway ? "&edge=gateway" : ""));
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException("Cannot sign lab authorization request", ex);
        }
    }
}
