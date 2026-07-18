package com.campushub.exception;

import com.campushub.auth.exception.ExpiredJwtException;
import com.campushub.auth.exception.InvalidCredentialsException;
import com.campushub.auth.exception.InvalidJwtException;
import com.campushub.common.ApiResponse;
import com.campushub.features.FeatureDisabledException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

/**
 * Central exception translation layer for REST controllers.
 * This keeps business logic out of controllers while producing uniform error payloads.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handles missing resource errors.
     *
     * @param exception not-found exception
     * @return standardized API error response
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(ResourceNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(exception.getMessage(), List.of(exception.getMessage())));
    }

    /**
     * Handles generic business rule violations.
     *
     * @param exception business exception
     * @return standardized API error response
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException exception) {
        if (exception.getMessage() != null && exception.getMessage().startsWith("COMMUNITY_SESSION_")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error(exception.getMessage(), List.of(exception.getMessage())));
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(exception.getMessage(), List.of(exception.getMessage())));
    }

    /**
     * Handles authentication failures from login and refresh workflows.
     *
     * @param exception authentication exception
     * @return standardized API error response
     */
    @ExceptionHandler({InvalidCredentialsException.class, InvalidJwtException.class, ExpiredJwtException.class})
    public ResponseEntity<ApiResponse<Void>> handleAuthenticationFailure(BusinessException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error(exception.getMessage(), List.of(exception.getMessage())));
    }

    /**
     * Handles conflict errors.
     *
     * @param exception conflict exception
     * @return standardized API error response
     */
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiResponse<Void>> handleConflict(ConflictException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(exception.getMessage(), List.of(exception.getMessage())));
    }

    /**
     * Handles forbidden errors.
     *
     * @param exception forbidden exception
     * @return standardized API error response
     */
    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiResponse<Void>> handleForbidden(ForbiddenException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error(exception.getMessage(), List.of(exception.getMessage())));
    }

    /**
     * Handles disabled feature requests.
     *
     * @param exception disabled feature exception
     * @return standardized API error response
     */
    @ExceptionHandler(FeatureDisabledException.class)
    public ResponseEntity<ApiResponse<Void>> handleFeatureDisabled(FeatureDisabledException exception) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiResponse.error(exception.getMessage(), List.of("FEATURE_DISABLED")));
    }

    /**
     * Handles database integrity conflicts.
     *
     * @param exception data integrity exception
     * @return standardized API error response
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrityViolation(DataIntegrityViolationException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiResponse.error("Request conflicts with existing data", List.of("Request conflicts with existing data")));
    }

    /**
     * Handles bean validation errors from request bodies.
     *
     * @param exception request validation exception
     * @return standardized API error response
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValid(MethodArgumentNotValidException exception) {
        List<String> errors = exception.getBindingResult().getFieldErrors().stream()
                .map(GlobalExceptionHandler::formatFieldError)
                .toList();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("Validation failed", errors));
    }

    /**
     * Handles malformed JSON and enum binding failures.
     *
     * @param exception message conversion exception
     * @return standardized API error response
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleHttpMessageNotReadable(HttpMessageNotReadableException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("Invalid request body", List.of("Invalid request body")));
    }

    /**
     * Handles query/path type conversion failures such as invalid enums and dates.
     *
     * @param exception type mismatch exception
     * @return standardized API error response
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodArgumentTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("Validation failed", List.of(exception.getName() + ": invalid value")));
    }

    /**
     * Handles constraint violations from path variables and query parameters.
     *
     * @param exception validation exception
     * @return standardized API error response
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(ConstraintViolationException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("Validation failed", List.of(exception.getMessage())));
    }

    /**
     * Handles unexpected runtime failures.
     *
     * @param exception unexpected exception
     * @return standardized API error response
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGenericException(Exception exception) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("An unexpected error occurred", List.of(exception.getMessage())));
    }

    private static String formatFieldError(FieldError fieldError) {
        return fieldError.getField() + ": " + fieldError.getDefaultMessage();
    }
}
