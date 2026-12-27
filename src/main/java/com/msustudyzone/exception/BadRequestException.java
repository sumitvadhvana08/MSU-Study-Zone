package com.msustudyzone.exception;

/**
 * Thrown when an incoming request contains invalid or conflicting state.
 */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
