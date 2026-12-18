package com.msarvagya.ordermanagement.dto.request;

import java.util.UUID;

public record OrderFulfillmentRequestDto(
        UUID orderId,
        UUID customerId
) {
}
