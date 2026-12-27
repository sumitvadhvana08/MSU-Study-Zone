package com.msustudyzone.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Standard API envelope for successful responses.
 *
 * @param success Indicates outcome
 * @param message Human readable status summary
 * @param data Response payload
 * @param <T> Payload type
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        String message,
        T data
) {
    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(true, message, data);
    }

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, "Operation successful", data);
    }

    public static <T> ApiResponse<T> success(String message) {
        return new ApiResponse<>(true, message, null);
    }
}
