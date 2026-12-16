package io.lmscontrol.identity.auth;

import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@EnabledIfEnvironmentVariable(named = "IDENTITY_MOODLE_LIVE_TEST", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
        properties = {"lms.bridge.enabled=true", "lms.bridge.browser-enabled=true",
                "server.address=127.0.0.1", "server.port=18082"})
class IdentityBrowserLiveTest {
    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17.6");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "IDENTITY_BROWSER_ENGINE_TEST", matches = "true")
    void chromiumEnforcesSameSiteDuringActualCrossSiteNavigation() throws Exception {
        var process = new ProcessBuilder("python3", "../../tests/containers/moodle_browser_engine.py")
                .redirectErrorStream(true).start();
        try {
            assertThat(process.waitFor(180, TimeUnit.SECONDS)).as("Chromium flow completed").isTrue();
            var result = new String(process.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            // Only allow static phase names, exception class names and a boolean into CI diagnostics.
            var safe = java.util.regex.Pattern.compile(
                    "Chromium diagnostic: stage=(startup|login-page|login-submit|login-dashboard|authorize-get|binding-cookie|consent-submit|callback-navigation|callback-result|session-denial|student-denial); error=[A-Za-z]{1,50}; form_action_blocked=(true|false)")
                    .matcher(result);
            String diagnostic = safe.find() ? safe.group() : "No sanitized browser diagnostic";
            assertThat(process.exitValue()).as("Chromium flow passed: %s", diagnostic).isZero();
            assertThat(result.contains("actual SameSite navigation"))
                    .as("Expected Chromium completion marker").isTrue();
        } finally {
            process.destroyForcibly();
        }
    }

    @Test
    void realBrowserProtocolUsesSignedConsentAndBoundCallbackWithoutCreatingSession() throws Exception {
        var process = new ProcessBuilder("python3", "../../tests/containers/moodle_browser_flow.py")
                .redirectErrorStream(true).start();
        try {
            assertThat(process.waitFor(180, TimeUnit.SECONDS)).as("Lab HTTP flow completed").isTrue();
            // Avoid logging arbitrary response bodies or URLs that may contain authorization codes.
            assertThat(process.exitValue()).as("Lab HTTP flow passed").isZero();
            var result = new String(process.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            assertThat(result.contains("logout before callback denied"))
                    .as("Expected completion marker").isTrue();
        } finally {
            process.destroyForcibly();
        }
    }
}
