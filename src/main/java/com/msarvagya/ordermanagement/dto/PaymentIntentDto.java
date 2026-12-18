package com.msarvagya.ordermanagement.dto;

public record PaymentIntentDto(
    String paymentIntentId,
    String clientSecret,
    long amountCents,
    String currency
){}
