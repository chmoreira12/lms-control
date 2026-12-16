package io.lmscontrol.academic;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AcademicServiceApplicationTest {

    @LocalServerPort
    private int port;

    @Test
    void healthProbesAreAvailableWithoutDisclosingDetails() throws Exception {
        for (String path : new String[]{"/actuator/health", "/actuator/health/liveness",
                "/actuator/health/readiness"}) {
            var response = get(path);
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.body()).contains("\"UP\"").doesNotContain("\"details\"", "\"components\"");
        }
    }

    @Test
    void academicAndAdministrativeRoutesAreDeniedUntilAuthenticationIsImplemented() throws Exception {
        for (String path : new String[]{"/api/v1/courses", "/actuator/env", "/actuator/prometheus"}) {
            assertThat(get(path).statusCode()).isEqualTo(403);
        }
    }

    private HttpResponse<String> get(String path) throws Exception {
        try (var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                    .timeout(Duration.ofSeconds(10)).GET().build();
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }
}
