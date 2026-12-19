package com.msarvagya.ordermanagement.dto.response;

import com.msarvagya.ordermanagement.enums.OrderStatus;

import java.time.Instant;
import java.util.UUID;

public record OrderResponseDto(
        UUID orderId,
        UUID customerId,
        OrderStatus orderStatus,
        Long totalAmount,
        String currency,
        Instant createdAt,
        Instant expiresAt
) {
}

