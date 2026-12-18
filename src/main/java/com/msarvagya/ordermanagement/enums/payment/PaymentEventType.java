package com.msarvagya.ordermanagement.enums.payment;

public enum PaymentEventType {
    INTENT_CREATED,
    PAYMENT_SUCCEEDED,
    PAYMENT_FAILED,
    PAYMENT_CANCELED,
    REFUND_INITIATED,
    REFUND_SUCCEEDED,
    REFUND_FAILED
}