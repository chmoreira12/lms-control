package io.lmscontrol.academic.integration.moodle;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.lmscontrol.academic.integration.moodle.MoodleIntegrationException.Kind.*;
import static org.assertj.core.api.Assertions.*;

class MoodleClientTest {

    private HttpServer server;
    private URI baseUrl;
    private final AtomicReference<String> requestBody = new AtomicReference<>();
    private final AtomicReference<String> requestMethod = new AtomicReference<>();
    private final AtomicReference<String> requestQuery = new AtomicReference<>();

    @BeforeEach
    void setup() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        baseUrl = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void sendsTokenInFormBodyAndMapsOnlySiteMetadata() {
        respond(200, """
                {"sitename":"Lab","siteurl":"http://moodle.test:18080","username":"private"}
                """);
        assertThat(client().getSiteInfo()).isEqualTo(new MoodleSiteInfo("Lab", "http://moodle.test:18080"));
        assertThat(requestMethod.get()).isEqualTo("POST");
        assertThat(requestQuery.get()).isNull();
        assertThat(requestBody.get()).contains("wstoken=synthetic-token",
                "wsfunction=core_webservice_get_site_info", "moodlewsrestformat=json");
    }

    @Test
    void detectsMoodleAuthorizationErrorEvenOnHttp200AndRedactsPayload() {
        respond(200, """
                {"exception":"moodle_exception","errorcode":"invalidtoken","message":"synthetic-token private"}
                """);
        assertThatThrownBy(() -> client().getSiteInfo())
                .isInstanceOfSatisfying(MoodleIntegrationException.class, ex -> {
                    assertThat(ex.kind()).isEqualTo(AUTHORIZATION);
                    assertThat(ex.getMessage()).doesNotContain("synthetic-token", "private");
                    assertThat(ex.getCause()).isNull();
                });
    }

    @Test
    void detectsOtherMoodleErrors() {
        respond(200, "{\"exception\":\"moodle_exception\",\"errorcode\":\"invalidparameter\"}");
        assertKind(REMOTE_REJECTED);
    }

    @Test
    void mapsHttpFailureWithoutUpstreamBody() {
        respond(503, "synthetic-token");
        assertKind(HTTP_FAILURE);
    }

    @Test
    void rejectsMalformedJson() {
        respond(200, "<html>unexpected</html>");
        assertKind(INVALID_RESPONSE);
    }

    @Test
    void rejectsIncompleteJson() {
        respond(200, "{\"sitename\":\"Lab\"}");
        assertKind(INVALID_RESPONSE);
    }

    @Test
    void doesNotFollowRedirect() {
        server.createContext("/webservice/rest/server.php", exchange -> {
            exchange.getResponseHeaders().add("Location", baseUrl + "/unexpected");
            exchange.sendResponseHeaders(307, -1);
            exchange.close();
        });
        server.createContext("/unexpected", exchange -> {
            requestBody.set("redirect followed");
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
        assertKind(HTTP_FAILURE);
        assertThat(requestBody.get()).isNull();
    }

    @Test
    void boundsSlowRequests() {
        server.createContext("/webservice/rest/server.php", exchange -> {
            try {
                Thread.sleep(1200);
                exchange.sendResponseHeaders(200, -1);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            } finally {
                exchange.close();
            }
        });
        server.start();
        var shortClient = new MoodleClient(baseUrl, "synthetic-token",
                Duration.ofSeconds(1), Duration.ofMillis(150));
        assertThatThrownBy(shortClient::getSiteInfo)
                .isInstanceOfSatisfying(MoodleIntegrationException.class,
                        ex -> assertThat(ex.kind()).isEqualTo(TRANSPORT_FAILURE));
    }

    @Test
    void rejectsInsecureExternalUrlAndMissingToken() {
        assertThatIllegalArgumentException().isThrownBy(() -> new MoodleClient(
                URI.create("http://example.invalid"), "synthetic-token", Duration.ofSeconds(1), Duration.ofSeconds(1)));
        assertThatIllegalArgumentException().isThrownBy(() -> new MoodleClient(
                URI.create("http://moodle"), "synthetic-token", Duration.ofSeconds(1), Duration.ofSeconds(1)));
        assertThatIllegalArgumentException().isThrownBy(() -> new MoodleClient(
                baseUrl, "", Duration.ofSeconds(1), Duration.ofSeconds(1)));
    }

    private void assertKind(MoodleIntegrationException.Kind kind) {
        assertThatThrownBy(() -> client().getSiteInfo())
                .isInstanceOfSatisfying(MoodleIntegrationException.class, ex -> {
                    assertThat(ex.kind()).isEqualTo(kind);
                    assertThat(ex.getMessage()).doesNotContain("synthetic-token");
                });
    }

    private MoodleClient client() {
        return new MoodleClient(baseUrl, "synthetic-token", Duration.ofSeconds(2), Duration.ofSeconds(2));
    }

    private void respond(int status, String body) {
        server.createContext("/webservice/rest/server.php", exchange -> {
            requestMethod.set(exchange.getRequestMethod());
            requestQuery.set(exchange.getRequestURI().getRawQuery());
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (var output = exchange.getResponseBody()) {
                output.write(bytes);
            }
        });
        server.start();
    }
}
