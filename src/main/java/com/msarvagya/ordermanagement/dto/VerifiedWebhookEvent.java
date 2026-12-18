package com.msarvagya.ordermanagement.dto;

import java.util.UUID;

public record VerifiedWebhookEvent(
        String stripeEventId,
        String eventType,
        String paymentIntentId,
        UUID orderId,
        Long amountMinorUnits,
        String currency,
        String failureReason
) {
}
