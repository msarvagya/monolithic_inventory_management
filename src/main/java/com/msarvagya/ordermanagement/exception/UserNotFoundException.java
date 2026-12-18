package com.msarvagya.ordermanagement.exception;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException() {
        super("Unauthenticated user");
    }
}
