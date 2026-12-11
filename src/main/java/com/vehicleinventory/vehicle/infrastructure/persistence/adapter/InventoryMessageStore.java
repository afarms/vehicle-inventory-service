package com.vehicleinventory.vehicle.infrastructure.persistence.adapter;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class InventoryMessageStore {
    private final JdbcTemplate jdbc;

    public InventoryMessageStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean claim(UUID messageId) {
        return jdbc.update("INSERT INTO processed_saga_commands (message_id) VALUES (?) ON CONFLICT DO NOTHING",
                messageId) == 1;
    }

    public void saveResponse(UUID messageId, String body) {
        jdbc.update("UPDATE processed_saga_commands SET response_body = ? WHERE message_id = ?", body, messageId);
    }

    public Optional<PendingResponse> lockNextResponse() {
        return jdbc.query("""
                SELECT message_id, response_body FROM processed_saga_commands
                WHERE response_body IS NOT NULL AND published_at IS NULL
                ORDER BY processed_at, message_id LIMIT 1 FOR UPDATE SKIP LOCKED
                """, (row, number) -> new PendingResponse(row.getObject("message_id", UUID.class),
                row.getString("response_body"))).stream().findFirst();
    }

    public void markPublished(UUID messageId) {
        jdbc.update("UPDATE processed_saga_commands SET published_at = CURRENT_TIMESTAMP WHERE message_id = ?",
                messageId);
    }

    public record PendingResponse(UUID messageId, String body) {}
}
