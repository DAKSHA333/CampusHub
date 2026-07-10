package com.campushub.auth.exception;

import com.campushub.exception.BusinessException;

/**
 * Raised when a JWT has expired.
 */
public class ExpiredJwtException extends BusinessException {

    /**
     * Creates the exception.
     *
     * @param message error message
     */
    public ExpiredJwtException(String message) {
        super(message);
    }
}