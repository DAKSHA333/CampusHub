package com.campushub.auth.exception;

import com.campushub.exception.BusinessException;

/**
 * Raised when a JWT cannot be parsed or fails validation.
 */
public class InvalidJwtException extends BusinessException {

    /**
     * Creates the exception.
     *
     * @param message error message
     */
    public InvalidJwtException(String message) {
        super(message);
    }
}