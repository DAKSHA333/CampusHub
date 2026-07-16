package com.campushub.user.service;

import com.campushub.exception.ForbiddenException;
import com.campushub.user.entity.User;
import org.springframework.stereotype.Component;

/**
 * Central guard for write actions that require a verified college account.
 */
@Component
public class VerifiedAccountGuard {

    private static final String VERIFICATION_REQUIRED_MESSAGE = "A verified college account is required for this action";

    /**
     * Ensures the user has completed account verification.
     *
     * @param user authenticated user
     */
    public void requireVerified(User user) {
        if (!user.isVerified()) {
            throw new ForbiddenException(VERIFICATION_REQUIRED_MESSAGE);
        }
    }
}
