package com.msarvagya.ordermanagement.exception;

import java.util.UUID;

public class OrderNotFoundException extends RuntimeException {
    public OrderNotFoundException(UUID orderId) {
        super(
                "Order with Id: " + orderId + " not found."
        );
    }
}
