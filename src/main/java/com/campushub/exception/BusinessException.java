package com.campushub.exception;

/**
 * Base runtime exception for business-rule violations in CampusHub.
 * Feature modules will throw this type when a domain rule is broken.
 */
public class BusinessException extends RuntimeException {

    /**
     * Creates a business exception with a message.
     *
     * @param message explanation of the failure
     */
    public BusinessException(String message) {
        super(message);
    }
}