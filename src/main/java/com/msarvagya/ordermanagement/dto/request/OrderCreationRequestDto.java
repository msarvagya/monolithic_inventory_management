package com.msarvagya.ordermanagement.dto.request;

import java.util.Map;
import java.util.UUID;

public record OrderCreationRequestDto(UUID customerId, Map<UUID, Integer> items) {
}
