package com.msustudyzone.exception;

/**
 * Thrown when an OTP request or verification exceeds rate limits or cooldown windows.
 */
public class TooManyRequestsException extends RuntimeException {
    public TooManyRequestsException(String message) {
        super(message);
    }
}
