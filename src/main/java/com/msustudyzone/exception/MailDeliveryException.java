package com.msustudyzone.exception;

/**
 * Thrown when an outgoing verification email cannot be delivered or mail is not configured.
 */
public class MailDeliveryException extends RuntimeException {
    public MailDeliveryException(String message) {
        super(message);
    }

    public MailDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
