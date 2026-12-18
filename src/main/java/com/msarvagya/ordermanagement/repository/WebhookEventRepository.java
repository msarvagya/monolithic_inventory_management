package com.msarvagya.ordermanagement.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
public class WebhookEventRepository {
    private final JdbcClient jdbcClient;

    public WebhookEventRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    /**
     * Atomically claims a Stripe event ID inside the caller's transaction.
     * @return true if newly inserted (caller should process), false if already processed.
     */

    public boolean tryClaimEvent(String stripeEventId, String eventType) {
        int rowsAffected = jdbcClient.sql("""
                INSERT INTO processed_webhook_events (stripe_event_id, event_type, processed_at) 
                VALUES (:eventId, :eventType, :processedAt) 
                ON CONFLICT (stripe_event_id) DO NOTHING
                """)
                .param("eventId", stripeEventId)
                .param("eventType", eventType)
                .param("processedAt", Instant.now())
                .update();
        return rowsAffected == 1;
    }

}
