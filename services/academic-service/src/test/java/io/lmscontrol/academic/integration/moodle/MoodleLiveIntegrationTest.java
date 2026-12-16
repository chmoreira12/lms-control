package io.lmscontrol.academic.integration.moodle;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@EnabledIfEnvironmentVariable(named = "MOODLE_LIVE_TEST", matches = "true")
class MoodleLiveIntegrationTest {

    private final URI base = URI.create(System.getenv("MOODLE_BASE_URL"));
    private final String token = System.getenv("MOODLE_SITE_PROBE_TOKEN");

    @Test
    void readsRealMoodleSiteMetadata() {
        var site = client(token).getSiteInfo();
        assertThat(site.siteName()).isEqualTo("LMS Control Lab");
        assertThat(site.siteUrl()).isEqualTo("http://moodle.test:18080");
    }

    @Test
    void rejectsInvalidToken() {
        assertThatThrownBy(() -> client("invalid-lab-probe-token").getSiteInfo())
                .isInstanceOfSatisfying(MoodleIntegrationException.class,
                        ex -> assertThat(ex.kind()).isEqualTo(MoodleIntegrationException.Kind.AUTHORIZATION));
    }

    @Test
    void restrictedProbeCannotCallCourseListing() throws Exception {
        // Test the Moodle-side allowlist directly; the production adapter exposes no such operation.
        var endpoint = URI.create(base.toString().replaceAll("/+$", "") + "/webservice/rest/server.php");
        var form = "wstoken=" + URLEncoder.encode(token, StandardCharsets.UTF_8)
                + "&wsfunction=core_course_get_courses&moodlewsrestformat=json";
        try (var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER).build()) {
            var response = http.send(HttpRequest.newBuilder(endpoint)
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form)).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).isEqualTo(200);
            var json = JsonMapper.builder().build().readTree(response.body());
            assertThat(json.has("exception") || json.has("errorcode"))
                    .as("Restricted service must reject functions outside the allowlist").isTrue();
        }
    }

    private MoodleClient client(String credential) {
        return new MoodleClient(base, credential, Duration.ofSeconds(5), Duration.ofSeconds(15));
    }
}
