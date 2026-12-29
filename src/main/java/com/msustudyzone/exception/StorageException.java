package com.msustudyzone.exception;

/**
 * Thrown when remote file storage operations fail.
 * Extends IllegalStateException for backward compatibility with existing callers and tests.
 */
public class StorageException extends IllegalStateException {

    public StorageException(String message) {
        super(message);
    }

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
