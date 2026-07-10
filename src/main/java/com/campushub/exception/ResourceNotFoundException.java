package com.campushub.exception;

/**
 * Exception used when a requested resource does not exist.
 * This is mapped centrally to a consistent HTTP 404 response.
 */
public class ResourceNotFoundException extends BusinessException {

    /**
     * Creates a not-found exception.
     *
     * @param message explanation of the missing resource
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }
}