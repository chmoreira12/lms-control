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
                "lms.bridge.session-enabled=true", "server.address=127.0.0.1", "server.port=18082"})
class CentralSessionLiveTest {
    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17.6");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Test
    void actualHttpSessionLifecycle() throws Exception {
        run("moodle_central_session.py", "Central session HTTP:");
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "IDENTITY_BROWSER_ENGINE_TEST", matches = "true")
    void actualChromiumSessionCookie() throws Exception {
        run("moodle_central_browser.py", "Central session Chromium:");
    }

    private void run(String script, String marker) throws Exception {
        var process = new ProcessBuilder("python3", "../../tests/containers/" + script)
                .redirectErrorStream(true).start();
        try {
            assertThat(process.waitFor(180, TimeUnit.SECONDS)).as("Central session lab completed").isTrue();
            var output = new String(process.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            var safe = java.util.regex.Pattern.compile(
                    "Central session diagnostic: stage=(startup|anonymous|issue|rotation|csrf|logout|moodle-logout|domain-denial|login|consent|cookie|session); error=[A-Za-z]{1,50}")
                    .matcher(output);
            assertThat(process.exitValue()).as("Central session lab passed: %s",
                    safe.find() ? safe.group() : "No sanitized diagnostic").isZero();
            assertThat(output.contains(marker)).isTrue();
        } finally {
            process.destroyForcibly();
        }
    }
}
