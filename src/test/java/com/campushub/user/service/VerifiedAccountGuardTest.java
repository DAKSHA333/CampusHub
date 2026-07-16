package com.campushub.user.service;

import com.campushub.exception.ForbiddenException;
import com.campushub.user.entity.User;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VerifiedAccountGuardTest {

    private final VerifiedAccountGuard guard = new VerifiedAccountGuard();

    @Test
    void requireVerifiedShouldAllowVerifiedUsers() {
        User user = new User();
        user.setVerified(true);

        assertThatNoException().isThrownBy(() -> guard.requireVerified(user));
    }

    @Test
    void requireVerifiedShouldRejectUnverifiedUsers() {
        User user = new User();
        user.setVerified(false);

        assertThatThrownBy(() -> guard.requireVerified(user))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("A verified college account is required for this action");
    }
}
