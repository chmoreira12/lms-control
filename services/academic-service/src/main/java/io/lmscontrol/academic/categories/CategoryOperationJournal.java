package io.lmscontrol.academic.categories;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Durable local intent and terminal result; no blind replay after dispatch. */
@Repository
class CategoryOperationJournal {
    private final JdbcTemplate jdbc;
    CategoryOperationJournal(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    record Entry(UUID operationId, String action, String status, Long categoryId, String hash,
                 String createdAt, String updatedAt) {
        View view() { return new View(operationId, action, status, categoryId, createdAt, updatedAt); }
    }
    record View(UUID operationId, String action, String status, Long categoryId, String createdAt, String updatedAt) {}

    boolean reserve(CategoryCommand command, long actor) {
        return jdbc.update("""
                INSERT INTO academic_operation(operation_id, correlation_id, operation_type, actor_reference, status, request_hash)
                VALUES (?, ?, ?, ?, 'PENDING', ?) ON CONFLICT DO NOTHING
                """, command.id(), command.id(), "CATEGORY_" + command.action(), Long.toString(actor), command.hash()) == 1;
    }

    private static Entry map(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        return new Entry(rs.getObject("operation_id", UUID.class), rs.getString("operation_type").substring(9),
                rs.getString("status"), rs.getObject("category_id", Long.class), rs.getString("request_hash"),
                rs.getTimestamp("created_at").toInstant().toString(), rs.getTimestamp("updated_at").toInstant().toString());
    }

    Optional<Entry> find(UUID id, long actor) {
        return jdbc.query("""
                SELECT * FROM academic_operation WHERE operation_id = ? AND actor_reference = ?
                AND operation_type LIKE 'CATEGORY_%' AND request_hash IS NOT NULL
                """, CategoryOperationJournal::map, id, Long.toString(actor)).stream().findFirst();
    }

    List<View> recent(long actor) {
        return jdbc.query("""
                SELECT * FROM academic_operation WHERE actor_reference = ? AND operation_type LIKE 'CATEGORY_%'
                AND request_hash IS NOT NULL ORDER BY created_at DESC, operation_id DESC LIMIT 50
                """, CategoryOperationJournal::map, Long.toString(actor)).stream().map(Entry::view).toList();
    }

    void complete(UUID id, long actor, String status, Long categoryId) {
        if (!java.util.Set.of("SUCCEEDED", "REJECTED", "UNKNOWN").contains(status))
            throw new IllegalArgumentException("Invalid outcome");
        jdbc.update("""
                UPDATE academic_operation SET status = ?, category_id = ?, updated_at = CURRENT_TIMESTAMP
                WHERE operation_id = ? AND actor_reference = ? AND status IN ('PENDING', 'UNKNOWN')
                """, status, categoryId, id, Long.toString(actor));
    }
}
