package com.msarvagya.ordermanagement.entity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

@Getter
@Entity
@Immutable
@AllArgsConstructor
@Table(name = "processed_webhook_events")
public class ProcessedWebhookEvent {

    @Id
    @Column(name = "stripe_event_id", nullable = false, updatable = false, length = 255)
    private String stripeEventId;

    @Column(name = "event_type", nullable = false, updatable = false, length = 255)
    private String eventType;

//    @Column(name = "stripe_payment_intent_id", updatable = false, length = 255)
//    private String stripePaymentIntentId;

    @Column(name = "processed_at", nullable = false, updatable = false)
    private Instant processedAt;

    protected ProcessedWebhookEvent() {
        // Required by JPA specification
    }

}
