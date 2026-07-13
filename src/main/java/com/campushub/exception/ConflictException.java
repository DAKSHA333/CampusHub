package com.campushub.exception;

/**
 * Exception used when a request conflicts with existing state.
 */
public class ConflictException extends BusinessException {

    /**
     * Creates a conflict exception.
     *
     * @param message conflict explanation
     */
    public ConflictException(String message) {
        super(message);
    }
}
