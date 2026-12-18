package com.msarvagya.ordermanagement.exception;

public class UnauthenticatedUserException extends RuntimeException {
    public UnauthenticatedUserException() {
        super("User is not authenticated.");
    }
}
