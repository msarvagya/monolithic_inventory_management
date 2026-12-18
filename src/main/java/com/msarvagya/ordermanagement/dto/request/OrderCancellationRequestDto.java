package com.msarvagya.ordermanagement.dto.request;

import java.util.UUID;

public record OrderCancellationRequestDto(
        UUID orderId,
        UUID customerId,
        String cancellationReason
) {
}
