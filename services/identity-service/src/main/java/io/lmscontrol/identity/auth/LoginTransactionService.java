package io.lmscontrol.identity.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import static io.lmscontrol.identity.auth.GrantExchangeException.Kind.INVALID_GRANT;

/** Internal login orchestration. No public callback, session issuance or authentication bypass. */
@Service
@ConditionalOnProperty(name = "lms.bridge.enabled", havingValue = "true")
public class LoginTransactionService {
    static final Duration TTL = Duration.ofMinutes(3);
    private final LoginTransactionStore store;
    private final GrantRedeemer redeemer;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    @org.springframework.beans.factory.annotation.Autowired
    public LoginTransactionService(LoginTransactionStore store, GrantRedeemer redeemer) {
        this(store, redeemer, Clock.systemUTC());
    }

    LoginTransactionService(LoginTransactionStore store, GrantRedeemer redeemer, Clock clock) {
        this.store = store;
        this.redeemer = redeemer;
        this.clock = clock;
    }

    public record PendingLogin(String state, String browserBinding, String challenge) {
        @Override public String toString() { return "PendingLogin[redacted]"; }
    }

    public PendingLogin begin() {
        String state = randomValue();
        String binding = randomValue();
        String verifier = randomValue();
        var now = clock.instant();
        store.insert(digest(state), digest(binding), verifier, now.plus(TTL), now);
        return new PendingLogin(state, binding, encode(hash(verifier)));
    }

    public RedeemedActor complete(String state, String browserBinding, String code) {
        if (!valid(state) || !valid(browserBinding) || code == null || !code.matches("[a-f0-9]{64}")) {
            throw new GrantExchangeException(INVALID_GRANT);
        }
        String verifier = store.consume(digest(state), digest(browserBinding), clock.instant())
                .orElseThrow(() -> new GrantExchangeException(INVALID_GRANT));
        // Never retry automatically: the remote grant may already have been consumed.
        return redeemer.redeem(code, verifier);
    }

    private static boolean valid(String value) {
        return value != null && value.matches("[A-Za-z0-9_-]{43}");
    }

    private String randomValue() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return encode(bytes);
    }

    private static String encode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String digest(String input) {
        return HexFormat.of().formatHex(hash(input));
    }

    private static byte[] hash(String input) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.US_ASCII));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
