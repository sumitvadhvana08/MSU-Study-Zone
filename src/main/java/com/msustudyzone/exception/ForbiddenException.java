package com.msustudyzone.exception;

/**
 * Thrown when an authenticated user does not have permission for the requested resource.
 */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
