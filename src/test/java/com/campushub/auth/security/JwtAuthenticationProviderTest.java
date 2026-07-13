package com.campushub.auth.security;

import com.campushub.auth.entity.Role;
import com.campushub.auth.exception.InvalidJwtException;
import com.campushub.user.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetailsService;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtAuthenticationProviderTest {

    @Test
    void validTokenForSuspendedUserShouldBeRejected() {
        JwtService jwtService = mock(JwtService.class);
        UserDetailsService userDetailsService = mock(UserDetailsService.class);
        JwtAuthenticationProvider provider = new JwtAuthenticationProvider(jwtService, userDetailsService);

        User user = new User();
        user.setEmail("suspended@example.com");
        user.setPassword("encoded");
        user.setRole(Role.STUDENT);
        user.setEnabled(false);
        UserPrincipal principal = new UserPrincipal(user);

        when(jwtService.extractUsername("access-token")).thenReturn("suspended@example.com");
        when(userDetailsService.loadUserByUsername("suspended@example.com")).thenReturn(principal);
        when(jwtService.isTokenValid("access-token", principal)).thenReturn(true);

        assertThatThrownBy(() -> provider.authenticate(new JwtAuthenticationToken("access-token")))
                .isInstanceOf(InvalidJwtException.class)
                .hasMessage("JWT token is invalid");
    }
}
