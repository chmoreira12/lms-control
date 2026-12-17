package io.lmscontrol.gateway;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiGatewayApplicationTest {

    private static final AtomicInteger CALLS = new AtomicInteger();
    private static final HttpServer ACADEMIC = downstream("academic");
    private static final HttpServer IDENTITY = downstream("identity");

    @LocalServerPort
    private int port;

    @DynamicPropertySource
    static void routes(DynamicPropertyRegistry registry) {
        registry.add("lms.gateway.academic-url", () -> address(ACADEMIC));
        registry.add("lms.gateway.identity-url", () -> address(IDENTITY));
    }

    @AfterAll
    static void stop() {
        ACADEMIC.stop(0);
        IDENTITY.stop(0);
    }

    @Test
    void routesOnlyExplicitHealthEndpointsAndStripsCredentials() throws Exception {
        for (String service : new String[]{"academic", "identity"}) {
            var response = send("/health/" + service, "GET");
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.body()).contains(service, "UP");
            assertThat(response.headers().firstValue("Set-Cookie")).isEmpty();
        }
    }

    @Test
    void deniesAdministrativeRoutesAndNonGetHealthRequests() throws Exception {
        int before = CALLS.get();
        for (String path : new String[]{"/api/v1/courses", "/api/v1/categories", "/api/v1/auth/session", "/actuator/env",
                "/health/academic/extra", "/health/unknown"}) {
            assertThat(send(path, "GET").statusCode()).isEqualTo(403);
        }
        assertThat(send("/health/academic", "POST").statusCode()).isEqualTo(403);
        assertThat(CALLS.get()).isEqualTo(before);
    }

    @Test
    void localHealthDoesNotExposeDetails() throws Exception {
        var response = send("/actuator/health/readiness", "GET");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"UP\"").doesNotContain("\"details\"", "\"components\"");
    }

    private HttpResponse<String> send(String path, String method) throws Exception {
        try (var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", "Bearer synthetic")
                    .header("Cookie", "session=synthetic")
                    .header("X-Actor-Id", "forged")
                    .header("X-User-Id", "forged")
                    .method(method, HttpRequest.BodyPublishers.noBody()).build();
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }

    private static String address(HttpServer server) {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private static HttpServer downstream(String service) {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/actuator/health/readiness", exchange -> {
                CALLS.incrementAndGet();
                boolean leaked = exchange.getRequestHeaders().containsKey("Authorization")
                        || exchange.getRequestHeaders().containsKey("Cookie")
                        || exchange.getRequestHeaders().containsKey("X-Actor-Id")
                        || exchange.getRequestHeaders().containsKey("X-User-Id");
                byte[] body = ("{\"status\":\"UP\",\"service\":\"" + service + "\"}")
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.getResponseHeaders().add("Set-Cookie", "test=synthetic");
                exchange.sendResponseHeaders(leaked ? 500 : 200, body.length);
                try (var output = exchange.getResponseBody()) {
                    output.write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not start downstream test server", ex);
        }
    }
}
