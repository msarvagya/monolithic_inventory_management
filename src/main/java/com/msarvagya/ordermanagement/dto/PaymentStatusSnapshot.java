package com.msarvagya.ordermanagement.dto;

public record PaymentStatusSnapshot(
        String paymentIntentId,
        String status,
        long amountMinorUnits,
        String currency
) {}