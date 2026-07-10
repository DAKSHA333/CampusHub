package com.campushub.common;

import com.campushub.util.DateTimeUtils;

import java.time.Instant;
import java.util.List;

/**
 * Standard API response wrapper used across the backend.
 * This keeps controller payloads consistent for success and error responses.
 */
public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        List<String> errors,
        Instant timestamp
) {

    /**
     * Creates a successful API response with data.
     *
     * @param message response message
     * @param data response payload
     * @param <T> payload type
     * @return success response envelope
     */
    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(true, message, data, List.of(), DateTimeUtils.nowUtc());
    }

    /**
     * Creates a successful API response without data.
     *
     * @param message response message
     * @return success response envelope
     */
    public static ApiResponse<Void> success(String message) {
        return new ApiResponse<>(true, message, null, List.of(), DateTimeUtils.nowUtc());
    }

    /**
     * Creates an error API response.
     *
     * @param message error message
     * @param errors detailed error messages
     * @return error response envelope
     */
    public static ApiResponse<Void> error(String message, List<String> errors) {
        return new ApiResponse<>(false, message, null, errors == null ? List.of() : List.copyOf(errors), DateTimeUtils.nowUtc());
    }
}