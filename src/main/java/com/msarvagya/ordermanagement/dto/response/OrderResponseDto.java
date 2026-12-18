package com.msarvagya.ordermanagement.dto.response;

import com.msarvagya.ordermanagement.entity.Order;
import com.msarvagya.ordermanagement.entity.CheckoutItem;
import com.msarvagya.ordermanagement.enums.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Currency;
import java.util.Set;
import java.util.UUID;

public record OrderResponseDto(
        UUID orderId,
        UUID customerId,
        OrderStatus orderStatus,
        Long totalAmount,
        String currency,
        Instant createdAt,
        Instant updatedAt
) {
}

