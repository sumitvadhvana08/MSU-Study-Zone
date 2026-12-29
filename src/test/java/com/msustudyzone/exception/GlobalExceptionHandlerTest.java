package com.msustudyzone.exception;

import com.msustudyzone.dto.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void returns503ForDatabaseConnectionFailureWithoutLeakingCredentials() {
        CannotGetJdbcConnectionException ex = new CannotGetJdbcConnectionException(
                "Failed to connect to postgresql://user:secretpass@host:5432/db",
                new SQLException("Connection refused")
        );
        ResponseEntity<ErrorResponse> res = handler.handleDatabaseConnection(ex);
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, res.getStatusCode());
        assertNotNull(res.getBody());
        assertFalse(res.getBody().message().contains("secretpass"));
    }

    @Test
    void returns503ForTransactionConnectionFailure() {
        CannotCreateTransactionException ex = new CannotCreateTransactionException("Could not open JDBC Connection");
        ResponseEntity<ErrorResponse> res = handler.handleDatabaseConnection(ex);
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, res.getStatusCode());
    }

    @Test
    void returns409ForDataIntegrityViolation() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException("duplicate key");
        ResponseEntity<ErrorResponse> res = handler.handleDataIntegrity(ex);
        assertEquals(HttpStatus.CONFLICT, res.getStatusCode());
    }

    @Test
    void returns413ForOversizedUpload() {
        MaxUploadSizeExceededException ex = new MaxUploadSizeExceededException(20L * 1024 * 1024);
        ResponseEntity<ErrorResponse> res = handler.handleMaxUploadSize(ex);
        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, res.getStatusCode());
        assertNotNull(res.getBody());
        assertEquals("File size exceeds the 20 MB maximum limit", res.getBody().message());
    }
}
