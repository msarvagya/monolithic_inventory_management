package com.msarvagya.ordermanagement.exception;

import com.msarvagya.ordermanagement.dto.response.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;


@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<ApiError> handelInsufficientStockException(InsufficientStockException ex) {
        return build(
                HttpStatus.CONFLICT,
                "STOCK_UNAVAILABLE",
                ex.getMessage(),
                null
        );
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiError> handleRuntimeException(RuntimeException ex) {
        return build (
                HttpStatus.INTERNAL_SERVER_ERROR,
                "SOMETHING_WENT_WRONG",
                ex.getMessage(),
                null
        );
    }

    private ResponseEntity<ApiError> build(
            HttpStatus status, String code, String message, Map<String, String> details) {
        return ResponseEntity.status(status)
                .body(new ApiError(status.value(), code, message, details, Instant.now()));
    }
}
