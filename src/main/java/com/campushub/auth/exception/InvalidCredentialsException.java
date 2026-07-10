package com.campushub.auth.exception;

import com.campushub.exception.BusinessException;

/**
 * Raised when authentication credentials do not match a stored account.
 */
public class InvalidCredentialsException extends BusinessException {

    /**
     * Creates the exception.
     *
     * @param message error message
     */
    public InvalidCredentialsException(String message) {
        super(message);
    }
}