package io.lmscontrol.identity.integration.moodle;

import com.sun.net.httpserver.HttpServer;
import io.lmscontrol.identity.auth.GrantExchangeException;
import io.lmscontrol.identity.auth.RedeemedActor;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static io.lmscontrol.identity.auth.GrantExchangeException.Kind.*;
import static org.assertj.core.api.Assertions.*;

class MoodleGrantClientTest {
    private static final String SECRET = "a".repeat(64);
    private static final String CODE = "b".repeat(64);
    private static final String VERIFIER = "v".repeat(43);
    private final AtomicInteger calls = new AtomicInteger();
    private final AtomicReference<String> received = new AtomicReference<>();
    private HttpServer server;
    private URI origin;

    @BeforeEach
    void setup() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        origin = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void stop() { server.stop(0); }

    @Test
    void sendsOnlyFixedBackchannelRequest() {
        var expiry = java.time.Instant.now().plusSeconds(600).truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
        String handle = "c".repeat(64);
        respond(200, "{\"userid\":42,\"scope\":\"category\",\"handle\":\"" + handle
                + "\",\"expires_at\":" + expiry.getEpochSecond() + "}");
        assertThat(client().redeem(CODE, VERIFIER)).isEqualTo(new RedeemedActor(42, RedeemedActor.Scope.CATEGORY, handle, expiry));
        assertThat(received.get()).contains("POST", SECRET, "code=" + CODE, "verifier=" + VERIFIER)
                .doesNotContain("Cookie=", "query=");
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    void rejectsServiceCredentialFailureWithoutLeakingResponse() {
        respond(401, SECRET + CODE + VERIFIER);
        assertKind(SERVICE_DENIED);
    }

    @Test
    void rejectsInvalidGrant() {
        respond(403, "{\"error\":\"invalid_grant\"}");
        assertKind(INVALID_GRANT);
    }

    @Test
    void rejectsMalformedResponse() {
        respond(200, "{\"userid\":42,\"scope\":\"admin\"}");
        assertKind(INVALID_RESPONSE);
    }

    @Test
    void rejectsExtraResponseFields() {
        respond(200, "{\"userid\":42,\"scope\":\"system\",\"token\":\"secret\"}");
        assertKind(INVALID_RESPONSE);
    }

    @Test
    void rejectsRedirectWithoutRetrying() {
        respond(303, "");
        assertKind(UNAVAILABLE);
    }

    @Test
    void rejectsInvalidLocalInputWithoutHttpCall() {
        respond(200, "{}");
        assertThatThrownBy(() -> client().redeem("bad", VERIFIER))
                .isInstanceOfSatisfying(GrantExchangeException.class,
                        ex -> assertThat(ex.kind()).isEqualTo(INVALID_GRANT));
        assertThat(calls.get()).isZero();
    }

    @Test
    void publicConfigurationRejectsOtherOrigins() {
        assertThatIllegalArgumentException().isThrownBy(() -> new MoodleGrantClient(
                origin, SECRET, Duration.ofSeconds(1), Duration.ofSeconds(1)));
    }

    private RedeemedActor actor() {
        return new RedeemedActor(42, RedeemedActor.Scope.CATEGORY, "c".repeat(64),
                java.time.Instant.now().plusSeconds(600).truncatedTo(java.time.temporal.ChronoUnit.SECONDS));
    }

    @Test
    void revalidatesExactActorWithoutCookiesOrRedirects() {
        var actor = actor();
        respondAt("/local/lmscontrol/validate.php", 200,
                "{\"userid\":42,\"scope\":\"category\",\"expires_at\":" + actor.expiresAt().getEpochSecond() + "}");
        client().verify(actor);
        assertThat(received.get()).contains("POST", SECRET, "handle=" + actor.handle())
                .doesNotContain("Cookie=", "query=");
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    void rejectsChangedScopeOnRevalidation() {
        var actor = actor();
        respondAt("/local/lmscontrol/validate.php", 200,
                "{\"userid\":42,\"scope\":\"system\",\"expires_at\":" + actor.expiresAt().getEpochSecond() + "}");
        assertThatThrownBy(() -> client().verify(actor))
                .isInstanceOfSatisfying(GrantExchangeException.class, ex -> assertThat(ex.kind()).isEqualTo(INVALID_GRANT));
    }

    @Test
    void rejectsRevokedHandle() {
        respondAt("/local/lmscontrol/validate.php", 403, "{}");
        assertThatThrownBy(() -> client().verify(actor()))
                .isInstanceOfSatisfying(GrantExchangeException.class, ex -> assertThat(ex.kind()).isEqualTo(INVALID_GRANT));
    }

    @Test
    void unavailableAuthorityFailsClosed() {
        respondAt("/local/lmscontrol/validate.php", 503, SECRET);
        assertThatThrownBy(() -> client().verify(actor()))
                .isInstanceOfSatisfying(GrantExchangeException.class, ex -> {
                    assertThat(ex.kind()).isEqualTo(UNAVAILABLE);
                    assertThat(ex.getMessage()).doesNotContain(SECRET);
                });
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    void expiredHandleDoesNotContactAuthority() {
        respondAt("/local/lmscontrol/validate.php", 200, "{}");
        var actor = new RedeemedActor(42, RedeemedActor.Scope.CATEGORY, "c".repeat(64), java.time.Instant.EPOCH);
        assertThatThrownBy(() -> client().verify(actor))
                .isInstanceOfSatisfying(GrantExchangeException.class, ex -> assertThat(ex.kind()).isEqualTo(INVALID_GRANT));
        assertThat(calls.get()).isZero();
    }

    @Test
    void revokesOnlyThroughFixedBackchannel() {
        var actor = actor();
        respondAt("/local/lmscontrol/revoke.php", 200, "{\"revoked\":true}");
        client().revoke(actor.handle());
        assertThat(received.get()).contains("POST", SECRET, "handle=" + actor.handle())
                .doesNotContain("Cookie=", "query=");
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    void rejectsUnconfirmedRevocation() {
        respondAt("/local/lmscontrol/revoke.php", 200, "{\"revoked\":false}");
        assertThatThrownBy(() -> client().revoke(actor().handle()))
                .isInstanceOfSatisfying(GrantExchangeException.class, ex -> assertThat(ex.kind()).isEqualTo(INVALID_RESPONSE));
    }

    private MoodleGrantClient client() {
        return new MoodleGrantClient(origin, SECRET, Duration.ofSeconds(2), Duration.ofSeconds(2), true);
    }

    private void assertKind(GrantExchangeException.Kind kind) {
        assertThatThrownBy(() -> client().redeem(CODE, VERIFIER))
                .isInstanceOfSatisfying(GrantExchangeException.class, ex -> {
                    assertThat(ex.kind()).isEqualTo(kind);
                    assertThat(ex.getMessage()).doesNotContain(SECRET, CODE, VERIFIER);
                    assertThat(ex.getCause()).isNull();
                });
        assertThat(calls.get()).isEqualTo(1);
    }

    private void respond(int status, String body) {
        respondAt("/local/lmscontrol/redeem.php", status, body);
    }

    private void respondAt(String path, int status, String body) {
        server.createContext(path, exchange -> {
            calls.incrementAndGet();
            var headers = exchange.getRequestHeaders();
            received.set(exchange.getRequestMethod() + " " + headers.getFirst("X-LMS-Bridge-Secret")
                    + " " + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)
                    + (headers.containsKey("Cookie") ? " Cookie=" : "")
                    + (exchange.getRequestURI().getRawQuery() != null ? " query=" : ""));
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            if (status == 303) exchange.getResponseHeaders().add("Location", origin + "/local/lmscontrol/redeem.php");
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            try (var output = exchange.getResponseBody()) { output.write(bytes); }
        });
        server.start();
    }
}
