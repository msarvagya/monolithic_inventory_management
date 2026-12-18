package com.msarvagya.ordermanagement.exception;

import java.util.UUID;

public class UnauthorisedUserException extends RuntimeException {
    public UnauthorisedUserException(UUID userId, String operation) {
        super(
                "User with Id: " + userId + " is not authorized for \"" + operation +" \""
        );
    }
}
