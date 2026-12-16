package io.lmscontrol.identity.auth;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.Base64;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.assertj.core.api.Assertions.*;

@Testcontainers
@SpringBootTest
class LoginTransactionServiceTest {
    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17.6");
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", postgres::getJdbcUrl);
        r.add("spring.datasource.username", postgres::getUsername);
        r.add("spring.datasource.password", postgres::getPassword);
    }
    @Autowired LoginTransactionStore store;
    @Autowired JdbcTemplate jdbc;
    private static final String CODE = "a".repeat(64);
    private final Instant now = Instant.parse("2026-12-16T00:00:00Z");
    private final AtomicInteger calls = new AtomicInteger();

    @BeforeEach void reset() {
        jdbc.update("DELETE FROM login_transaction");
        calls.set(0);
    }

    private LoginTransactionService service(Instant instant, GrantRedeemer redeemer) {
        return new LoginTransactionService(store, redeemer, Clock.fixed(instant, ZoneOffset.UTC));
    }

    @Test void bindsStateAndBrowserAndConsumesOnce() throws Exception {
        var service = service(now, (code, verifier) -> {
            calls.incrementAndGet();
            return new RedeemedActor(1, RedeemedActor.Scope.SYSTEM, "b".repeat(64), now.plusSeconds(900));
        });
        var pending = service.begin();
        var verifier = jdbc.queryForObject("SELECT verifier FROM login_transaction", String.class);
        String expected = Base64.getUrlEncoder().withoutPadding().encodeToString(
                MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)));
        assertThat(pending.challenge()).isEqualTo(expected);
        assertThat(pending.toString()).doesNotContain(pending.state(), pending.browserBinding(), verifier);
        assertThat(jdbc.queryForObject("SELECT state_hash FROM login_transaction", String.class))
                .isNotEqualTo(pending.state());
        assertThatThrownBy(() -> service.complete(pending.state(), "x".repeat(43), CODE))
                .isInstanceOf(GrantExchangeException.class);
        assertThat(calls.get()).isZero();
        assertThat(service.complete(pending.state(), pending.browserBinding(), CODE).userId()).isEqualTo(1);
        assertThatThrownBy(() -> service.complete(pending.state(), pending.browserBinding(), CODE))
                .isInstanceOf(GrantExchangeException.class);
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test void expiredTransactionNeverCallsMoodle() {
        GrantRedeemer redeemer = (c, v) -> { calls.incrementAndGet(); return new RedeemedActor(1, RedeemedActor.Scope.SYSTEM, "b".repeat(64), now.plusSeconds(900)); };
        var pending = service(now, redeemer).begin();
        var later = service(now.plus(LoginTransactionService.TTL), redeemer);
        assertThatThrownBy(() -> later.complete(pending.state(), pending.browserBinding(), CODE))
                .isInstanceOf(GrantExchangeException.class);
        assertThat(calls.get()).isZero();
    }

    @Test void concurrentCallbacksOnlyOneReachesMoodle() throws Exception {
        var service = service(now, (c, v) -> {
            calls.incrementAndGet();
            return new RedeemedActor(1, RedeemedActor.Scope.CATEGORY, "b".repeat(64), now.plusSeconds(900));
        });
        var pending = service.begin();
        try (var pool = Executors.newFixedThreadPool(2)) {
            java.util.concurrent.Callable<Boolean> attempt = () -> {
                try { service.complete(pending.state(), pending.browserBinding(), CODE); return true; }
                catch (GrantExchangeException ex) { return false; }
            };
            var a = pool.submit(attempt);
            var b = pool.submit(attempt);
            assertThat(java.util.List.of(a.get(), b.get())).containsExactlyInAnyOrder(true, false);
        }
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test void remoteFailureConsumesTransaction() {
        var service = service(now, (c, v) -> {
            calls.incrementAndGet();
            throw new GrantExchangeException(GrantExchangeException.Kind.UNAVAILABLE);
        });
        var p = service.begin();
        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> service.complete(p.state(), p.browserBinding(), CODE))
                    .isInstanceOf(GrantExchangeException.class);
        }
        assertThat(calls.get()).isEqualTo(1);
    }
}
