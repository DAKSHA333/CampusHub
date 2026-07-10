package com.campushub.auth.exception;

import com.campushub.exception.BusinessException;

/**
 * Raised when a registration attempt uses an email that already exists.
 */
public class DuplicateEmailException extends BusinessException {

    /**
     * Creates the exception.
     *
     * @param message error message
     */
    public DuplicateEmailException(String message) {
        super(message);
    }
}