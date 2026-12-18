package com.msarvagya.ordermanagement.dto.response;

import java.time.Instant;
import java.util.Map;

public record ApiError(
        int status,
        String code,
        String message,
        Map<String, String> details,
        Instant timestamp
) {
}
