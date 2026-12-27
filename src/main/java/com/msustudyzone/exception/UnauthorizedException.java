package com.msustudyzone.exception;

/**
 * Thrown when an unauthenticated request attempts to access protected operations.
 */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
