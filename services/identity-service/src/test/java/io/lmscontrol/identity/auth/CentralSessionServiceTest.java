package io.lmscontrol.identity.auth;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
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
class CentralSessionServiceTest {
    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17.6");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", postgres::getJdbcUrl);
        r.add("spring.datasource.username", postgres::getUsername);
        r.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired CentralSessionStore store;
    @Autowired JdbcTemplate jdbc;
    private final Instant now = Instant.parse("2026-12-16T00:00:00Z");
    private final AtomicInteger calls = new AtomicInteger();
    private final AtomicReference<GrantExchangeException.Kind> failure = new AtomicReference<>();

    @BeforeEach void reset() {
        jdbc.update("DELETE FROM central_session");
        calls.set(0);
        failure.set(null);
    }

    private RedeemedActor actor(long seconds) {
        return new RedeemedActor(42, RedeemedActor.Scope.CATEGORY, "c".repeat(64), now.plusSeconds(seconds));
    }

    private CentralSessionService service(Instant time) {
        return new CentralSessionService(store, actor -> {
            calls.incrementAndGet();
            var kind = failure.get();
            if (kind != null) throw new GrantExchangeException(kind);
        }, Clock.fixed(time, ZoneOffset.UTC));
    }

    @Test void issuesOpaqueTokenWithDigestAndAuthorityBoundExpiry() {
        var service = service(now);
        var actor = actor(120);
        var session = service.issue(actor);
        assertThat(session.token()).matches("[A-Za-z0-9_-]{43}");
        assertThat(session.toString()).doesNotContain(session.token());
        assertThat(session.expiresAt()).isEqualTo(actor.expiresAt());
        assertThat(jdbc.queryForObject("SELECT token_hash FROM central_session", String.class))
                .matches("[a-f0-9]{64}").isNotEqualTo(session.token());
        assertThat(service.authenticate(session.token())).isEqualTo(actor);
        assertThat(service.authenticate(session.token())).isEqualTo(actor);
        assertThat(calls.get()).isEqualTo(3);
        assertThatThrownBy(() -> service.issue(actor)).isInstanceOf(GrantExchangeException.class);
    }

    @Test void capsLifetimeAndRejectsExpiredOrUnknownTokensLocally() {
        var session = service(now).issue(actor(3600));
        assertThat(session.expiresAt()).isEqualTo(now.plusSeconds(900));
        assertThatThrownBy(() -> service(now.plusSeconds(900)).authenticate(session.token()))
                .isInstanceOf(GrantExchangeException.class);
        assertThatThrownBy(() -> service(now).authenticate("x".repeat(43)))
                .isInstanceOf(GrantExchangeException.class);
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test void authorityOutageDeniesWithoutCachingAndRevocationDeletesSession() {
        var service = service(now);
        var session = service.issue(actor(120));
        failure.set(GrantExchangeException.Kind.UNAVAILABLE);
        assertThatThrownBy(() -> service.authenticate(session.token())).isInstanceOf(GrantExchangeException.class);
        failure.set(null);
        service.authenticate(session.token());
        failure.set(GrantExchangeException.Kind.INVALID_GRANT);
        assertThatThrownBy(() -> service.authenticate(session.token())).isInstanceOf(GrantExchangeException.class);
        failure.set(null);
        assertThatThrownBy(() -> service.authenticate(session.token())).isInstanceOf(GrantExchangeException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM central_session", Long.class)).isZero();
    }

    @Test void logoutIsIdempotentAndCannotReactivateOldToken() {
        var service = service(now);
        var session = service.issue(actor(120));
        service.logout(session.token());
        service.logout(session.token());
        assertThatThrownBy(() -> service.authenticate(session.token())).isInstanceOf(GrantExchangeException.class);
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test void logoutDuringAuthorityCheckIsDeniedAfterTheRoundTrip() {
        var session = service(now).issue(actor(120));
        var checking = new CentralSessionService(store, actor -> service(now).logout(session.token()),
                Clock.fixed(now, ZoneOffset.UTC));
        assertThatThrownBy(() -> checking.authenticate(session.token())).isInstanceOf(GrantExchangeException.class);
    }

    @Test void remoteRevocationFailureStillDeletesLocalSession() {
        var service = service(now);
        var session = service.issue(actor(120));
        assertThatThrownBy(() -> service.revoke(session.token(), handle -> {
            throw new GrantExchangeException(GrantExchangeException.Kind.UNAVAILABLE);
        })).isInstanceOf(GrantExchangeException.class);
        assertThatThrownBy(() -> service.authenticate(session.token())).isInstanceOf(GrantExchangeException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM central_session", Long.class)).isZero();
    }

    @Test void remoteRevocationIsCalledExactlyOnceForLocalToken() {
        var service = service(now);
        var session = service.issue(actor(120));
        var revoked = new AtomicReference<String>();
        service.revoke(session.token(), revoked::set);
        assertThat(revoked.get()).isEqualTo(actor(120).handle());
        service.revoke(session.token(), handle -> { throw new AssertionError("Repeated remote call"); });
    }

    @Test void deniedAuthorityDoesNotCreateSession() {
        failure.set(GrantExchangeException.Kind.UNAVAILABLE);
        assertThatThrownBy(() -> service(now).issue(actor(120))).isInstanceOf(GrantExchangeException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM central_session", Long.class)).isZero();
    }
}
