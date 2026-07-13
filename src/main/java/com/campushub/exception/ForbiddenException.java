package com.campushub.exception;

/**
 * Exception used when an authenticated user cannot perform an action.
 */
public class ForbiddenException extends BusinessException {

    /**
     * Creates a forbidden exception.
     *
     * @param message authorization failure explanation
     */
    public ForbiddenException(String message) {
        super(message);
    }
}
