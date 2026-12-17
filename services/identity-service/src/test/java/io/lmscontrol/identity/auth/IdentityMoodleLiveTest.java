package io.lmscontrol.identity.auth;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.assertj.core.api.Assertions.*;

@Testcontainers
@EnabledIfEnvironmentVariable(named = "IDENTITY_MOODLE_LIVE_TEST", matches = "true")
@SpringBootTest(properties = "lms.bridge.enabled=true")
class IdentityMoodleLiveTest {
    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17.6");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired LoginTransactionService transactions;
    @Autowired SessionRevalidator revalidator;
    @Autowired SessionRevoker revoker;

    @Test
    void javaOwnedPkceTransactionRedeemsActualManagerAndCannotBeReused() throws Exception {
        for (var scope : RedeemedActor.Scope.values()) {
            var pending = transactions.begin();
            String code = issue(pending.challenge(), scope.name().toLowerCase(java.util.Locale.ROOT));
            assertThatThrownBy(() -> transactions.complete(pending.state(), "x".repeat(43), code))
                    .isInstanceOf(GrantExchangeException.class);
            var actor = transactions.complete(pending.state(), pending.browserBinding(), code);
            assertThat(actor.userId()).isPositive();
            assertThat(actor.scope()).isEqualTo(scope);
            revalidator.verify(actor);
            revoker.revoke(actor.handle());
            revoker.revoke(actor.handle());
            assertThatThrownBy(() -> revalidator.verify(actor))
                    .isInstanceOfSatisfying(GrantExchangeException.class,
                            ex -> assertThat(ex.kind()).isEqualTo(GrantExchangeException.Kind.INVALID_GRANT));
            var invalid = new RedeemedActor(actor.userId(), actor.scope(), "0".repeat(64), actor.expiresAt());
            assertThatThrownBy(() -> revalidator.verify(invalid))
                    .isInstanceOfSatisfying(GrantExchangeException.class,
                            ex -> assertThat(ex.kind()).isEqualTo(GrantExchangeException.Kind.INVALID_GRANT));
            assertThatThrownBy(() -> transactions.complete(pending.state(), pending.browserBinding(), code))
                    .isInstanceOf(GrantExchangeException.class);
        }
    }

    @Test
    void loggedOutMoodleSessionCannotBeExchangedForAnActor() throws Exception {
        var pending = transactions.begin();
        String code = issue(pending.challenge(), "logout");
        assertThatThrownBy(() -> transactions.complete(pending.state(), pending.browserBinding(), code))
                .isInstanceOfSatisfying(GrantExchangeException.class,
                        ex -> assertThat(ex.kind()).isEqualTo(GrantExchangeException.Kind.INVALID_GRANT));
    }

    private String issue(String challenge, String scenario) throws Exception {
        var process = new ProcessBuilder("python3", "../../tests/containers/issue_identity_grant.py", scenario)
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        try {
            try (var input = process.getOutputStream()) {
                input.write((challenge + "\n").getBytes(StandardCharsets.US_ASCII));
            }
            if (!process.waitFor(90, TimeUnit.SECONDS) || process.exitValue() != 0) {
                throw new IllegalStateException("Real Moodle fixture grant issuance failed");
            }
            String code = new String(process.getInputStream().readAllBytes(), StandardCharsets.US_ASCII).strip();
            if (!code.matches("[a-f0-9]{64}")) {
                throw new IllegalStateException("Invalid fixture grant format");
            }
            return code;
        } finally {
            process.destroyForcibly();
        }
    }
}
