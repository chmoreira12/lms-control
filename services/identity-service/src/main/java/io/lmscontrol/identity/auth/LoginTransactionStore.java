package io.lmscontrol.identity.auth;

import java.time.Instant;
import java.sql.Timestamp;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Stores pending browser transactions, not authenticated sessions. */
@Repository
class LoginTransactionStore {
    private final JdbcTemplate jdbc;

    LoginTransactionStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    void insert(String stateHash, String browserHash, String verifier, Instant expiry, Instant now) {
        jdbc.update("DELETE FROM login_transaction WHERE expires_at <= ?", Timestamp.from(now));
        jdbc.update("""
                INSERT INTO login_transaction(state_hash, browser_hash, verifier, expires_at)
                VALUES (?, ?, ?, ?)
                """, stateHash, browserHash, verifier, Timestamp.from(expiry));
    }

    // Atomic PostgreSQL DELETE RETURNING: no second callback can obtain the verifier.
    Optional<String> consume(String stateHash, String browserHash, Instant now) {
        return jdbc.query("""
                DELETE FROM login_transaction
                WHERE state_hash = ? AND browser_hash = ? AND expires_at > ?
                RETURNING verifier
                """, (rs, row) -> rs.getString("verifier"),
                stateHash, browserHash, Timestamp.from(now)).stream().findFirst();
    }
}
