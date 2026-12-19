package com.msarvagya.ordermanagement.dto.response;

import com.msarvagya.ordermanagement.enums.OrderStatus;

import java.time.Instant;
import java.util.UUID;

public record OrderPaymentResponseDto(
        UUID orderId,
        UUID customerId,
        OrderStatus orderStatus,
        Long totalAmount,
        String currency,
        String clientSecret,
        Instant createdAt,
        Instant expiresAt
) {
}
