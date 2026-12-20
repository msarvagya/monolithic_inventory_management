package com.msarvagya.ordermanagement.dto.request;

import java.util.UUID;

public record OrderPaymentRequestDto(
        UUID orderId,
        UUID customerId
) {
}
