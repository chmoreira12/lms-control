package io.lmscontrol.identity.auth;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Private Identity database. The browser token is never persisted in raw form. */
@Repository
class CentralSessionStore {
    private final JdbcTemplate jdbc;

    CentralSessionStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    boolean insert(String hash, RedeemedActor actor, Instant now, Instant expiry) {
        jdbc.update("DELETE FROM central_session WHERE expires_at <= ?", Timestamp.from(now));
        return jdbc.update("""
                INSERT INTO central_session(token_hash, actor_id, actor_scope, authority_handle,
                    authority_expires_at, created_at, expires_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT DO NOTHING
                """, hash, actor.userId(), actor.scope().name(), actor.handle(),
                Timestamp.from(actor.expiresAt()), Timestamp.from(now), Timestamp.from(expiry)) == 1;
    }

    Optional<RedeemedActor> findActive(String hash, Instant now) {
        return jdbc.query("""
                SELECT actor_id, actor_scope, authority_handle, authority_expires_at
                FROM central_session WHERE token_hash = ? AND expires_at > ?
                """, (rs, row) -> new RedeemedActor(rs.getLong("actor_id"),
                RedeemedActor.Scope.valueOf(rs.getString("actor_scope")),
                rs.getString("authority_handle"), rs.getTimestamp("authority_expires_at").toInstant()),
                hash, Timestamp.from(now)).stream().findFirst();
    }

    Optional<String> removeAndReturnHandle(String hash) {
        return jdbc.query("""
                DELETE FROM central_session WHERE token_hash = ? RETURNING authority_handle
                """, (rs, row) -> rs.getString("authority_handle"), hash).stream().findFirst();
    }

    void delete(String hash) {
        jdbc.update("DELETE FROM central_session WHERE token_hash = ?", hash);
    }
}
