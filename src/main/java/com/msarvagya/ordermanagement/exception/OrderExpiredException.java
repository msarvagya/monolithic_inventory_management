package com.msarvagya.ordermanagement.exception;

public class OrderExpiredException extends RuntimeException {
    public OrderExpiredException() {
        super("Order is expired. You will get refund if amount is charged.");
    }
}
