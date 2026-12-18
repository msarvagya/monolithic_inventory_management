package com.msarvagya.ordermanagement.exception;

public class PaymentGatewayException extends RuntimeException {
    private final boolean retryable;

    public PaymentGatewayException(String message, boolean retryable, Throwable cause) {
        super(message, cause);
        this.retryable = retryable;
    }

    public boolean isRetryable() {
        return retryable;
    }
}