package com.campushub.auth.service;

import com.campushub.auth.dto.AuthenticationResponse;
import com.campushub.auth.dto.LoginRequest;
import com.campushub.auth.dto.RefreshTokenRequest;
import com.campushub.auth.dto.RegisterRequest;
import com.campushub.auth.entity.RefreshToken;
import com.campushub.auth.entity.Role;
import com.campushub.auth.exception.DuplicateEmailException;
import com.campushub.auth.exception.InvalidJwtException;
import com.campushub.auth.security.JwtService;
import com.campushub.auth.security.UserPrincipal;
import com.campushub.auth.repository.RefreshTokenRepository;
import com.campushub.user.dto.UserResponse;
import com.campushub.user.entity.User;
import com.campushub.user.mapper.UserMapper;
import com.campushub.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private AuthenticationServiceImpl authenticationService;

    @Test
    void registerShouldCreateStudentAccountAndIssueTokens() {
        RegisterRequest request = new RegisterRequest(
                "  Jane Student  ",
                "Jane.Student@campushub.edu",
                "Password123!",
                "+1-555-1010",
                "Computer Science",
                "3"
        );

        when(userRepository.existsByEmailIgnoreCase("jane.student@campushub.edu")).thenReturn(false);
        when(passwordEncoder.encode("Password123!")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            ReflectionTestUtils.setField(saved, "uuid", UUID.fromString("11111111-1111-1111-1111-111111111111"));
            ReflectionTestUtils.setField(saved, "createdAt", Instant.parse("2026-07-10T00:00:00Z"));
            ReflectionTestUtils.setField(saved, "updatedAt", Instant.parse("2026-07-10T00:00:00Z"));
            return saved;
        });
        when(jwtService.generateAccessToken(any(UserPrincipal.class), eq(Role.STUDENT))).thenReturn("access-token");
        when(jwtService.generateRefreshToken(any(UserPrincipal.class), eq(Role.STUDENT))).thenReturn("refresh-token");
        when(jwtService.getAccessTokenTtlSeconds()).thenReturn(900L);
        when(jwtService.getRefreshTokenTtlSeconds()).thenReturn(2592000L);
        when(userMapper.toResponse(any(User.class))).thenReturn(new UserResponse(
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                "Jane Student",
                "jane.student@campushub.edu",
                "+1-555-1010",
                "Computer Science",
                "3",
                Role.STUDENT,
                false,
                true,
                null,
                Instant.parse("2026-07-10T00:00:00Z"),
                Instant.parse("2026-07-10T00:00:00Z")
        ));

        AuthenticationResponse response = authenticationService.register(request);

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("refresh-token");
        assertThat(response.user().email()).isEqualTo("jane.student@campushub.edu");
        verify(refreshTokenRepository).save(any());
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getPassword()).isEqualTo("encoded-password");
        assertThat(userCaptor.getValue().getRole()).isEqualTo(Role.STUDENT);
        assertThat(userCaptor.getValue().isEnabled()).isTrue();
        assertThat(userCaptor.getValue().isVerified()).isFalse();
    }

    @Test
    void registerShouldRejectDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("jane.student@campushub.edu")).thenReturn(true);

        assertThatThrownBy(() -> authenticationService.register(new RegisterRequest(
                "Jane Student",
                "jane.student@campushub.edu",
                "Password123!",
                null,
                null,
                null
        ))).isInstanceOf(DuplicateEmailException.class)
                .hasMessage("Email is already registered");
    }

    @Test
    void loginShouldAuthenticateAndRotateTokens() {
        User user = new User();
        user.setEmail("jane.student@campushub.edu");
        user.setFullName("Jane Student");
        user.setPassword("encoded-password");
        user.setRole(Role.STUDENT);
        user.setEnabled(true);
        user.setVerified(false);
        ReflectionTestUtils.setField(user, "id", 1L);
        ReflectionTestUtils.setField(user, "uuid", UUID.fromString("11111111-1111-1111-1111-111111111111"));
        ReflectionTestUtils.setField(user, "createdAt", Instant.parse("2026-07-10T00:00:00Z"));
        ReflectionTestUtils.setField(user, "updatedAt", Instant.parse("2026-07-10T00:00:00Z"));

        Authentication springAuthentication = new UsernamePasswordAuthenticationToken(new UserPrincipal(user), null);

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(springAuthentication);
        when(userRepository.findByEmailIgnoreCase("jane.student@campushub.edu")).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(any(UserPrincipal.class), eq(Role.STUDENT))).thenReturn("access-token");
        when(jwtService.generateRefreshToken(any(UserPrincipal.class), eq(Role.STUDENT))).thenReturn("refresh-token");
        when(jwtService.getAccessTokenTtlSeconds()).thenReturn(900L);
        when(jwtService.getRefreshTokenTtlSeconds()).thenReturn(2592000L);
        when(userMapper.toResponse(any(User.class))).thenReturn(new UserResponse(
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                "Jane Student",
                "jane.student@campushub.edu",
                null,
                null,
                null,
                Role.STUDENT,
                false,
                true,
                null,
                Instant.parse("2026-07-10T00:00:00Z"),
                Instant.parse("2026-07-10T00:00:00Z")
        ));

        AuthenticationResponse response = authenticationService.login(new LoginRequest(
                "jane.student@campushub.edu",
                "Password123!"
        ));

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("refresh-token");
        verify(refreshTokenRepository).deleteByUser_Id(1L);
        verify(refreshTokenRepository).save(any());
    }

    @Test
    void refreshShouldRejectSuspendedUserAndRevokeStoredToken() {
        User user = new User();
        user.setEmail("jane.student@campushub.edu");
        user.setFullName("Jane Student");
        user.setPassword("encoded-password");
        user.setRole(Role.STUDENT);
        user.setEnabled(false);

        RefreshToken storedToken = new RefreshToken();
        storedToken.setUser(user);
        storedToken.setTokenHash("hash");
        storedToken.setExpiresAt(Instant.now().plusSeconds(300));
        storedToken.setRevoked(false);

        when(jwtService.isTokenExpired("refresh-token")).thenReturn(false);
        when(jwtService.extractTokenType("refresh-token")).thenReturn("refresh");
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(storedToken));

        assertThatThrownBy(() -> authenticationService.refresh(new RefreshTokenRequest("refresh-token")))
                .isInstanceOf(InvalidJwtException.class)
                .hasMessage("Refresh token is revoked");

        assertThat(storedToken.isRevoked()).isTrue();
        verify(refreshTokenRepository).save(storedToken);
    }

    @Test
    void refreshShouldRotateRefreshTokenAndRevokeOriginalToken() {
        User user = new User();
        user.setEmail("jane.student@campushub.edu");
        user.setFullName("Jane Student");
        user.setPassword("encoded-password");
        user.setRole(Role.STUDENT);
        user.setEnabled(true);
        user.setVerified(false);
        ReflectionTestUtils.setField(user, "id", 1L);
        ReflectionTestUtils.setField(user, "uuid", UUID.fromString("11111111-1111-1111-1111-111111111111"));
        ReflectionTestUtils.setField(user, "createdAt", Instant.parse("2026-07-10T00:00:00Z"));
        ReflectionTestUtils.setField(user, "updatedAt", Instant.parse("2026-07-10T00:00:00Z"));

        RefreshToken storedToken = new RefreshToken();
        storedToken.setUser(user);
        storedToken.setTokenHash("old-hash");
        storedToken.setExpiresAt(Instant.now().plusSeconds(300));
        storedToken.setRevoked(false);

        when(jwtService.isTokenExpired("refresh-token")).thenReturn(false);
        when(jwtService.extractTokenType("refresh-token")).thenReturn("refresh");
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(storedToken));
        when(jwtService.generateAccessToken(any(UserPrincipal.class), eq(Role.STUDENT))).thenReturn("new-access-token");
        when(jwtService.generateRefreshToken(any(UserPrincipal.class), eq(Role.STUDENT))).thenReturn("new-refresh-token");
        when(jwtService.getAccessTokenTtlSeconds()).thenReturn(900L);
        when(jwtService.getRefreshTokenTtlSeconds()).thenReturn(604800L);
        when(userMapper.toResponse(any(User.class))).thenReturn(new UserResponse(
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                "Jane Student",
                "jane.student@campushub.edu",
                null,
                null,
                null,
                Role.STUDENT,
                false,
                true,
                null,
                Instant.parse("2026-07-10T00:00:00Z"),
                Instant.parse("2026-07-10T00:00:00Z")
        ));

        AuthenticationResponse response = authenticationService.refresh(new RefreshTokenRequest("refresh-token"));

        assertThat(response.accessToken()).isEqualTo("new-access-token");
        assertThat(response.refreshToken()).isEqualTo("new-refresh-token");
        assertThat(storedToken.isRevoked()).isTrue();
        ArgumentCaptor<RefreshToken> tokenCaptor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository, times(2)).save(tokenCaptor.capture());
        assertThat(tokenCaptor.getAllValues().get(0)).isSameAs(storedToken);
        assertThat(tokenCaptor.getAllValues().get(1).getUser()).isSameAs(user);
        assertThat(tokenCaptor.getAllValues().get(1).isRevoked()).isFalse();
        assertThat(tokenCaptor.getAllValues().get(1).getTokenHash()).isNotBlank();
        assertThat(tokenCaptor.getAllValues().get(1).getTokenHash()).isNotEqualTo("new-refresh-token");
    }

    @Test
    void refreshShouldRejectPreviouslyRevokedToken() {
        User user = new User();
        user.setEmail("jane.student@campushub.edu");
        user.setRole(Role.STUDENT);
        user.setEnabled(true);

        RefreshToken storedToken = new RefreshToken();
        storedToken.setUser(user);
        storedToken.setTokenHash("hash");
        storedToken.setExpiresAt(Instant.now().plusSeconds(300));
        storedToken.setRevoked(true);

        when(jwtService.isTokenExpired("refresh-token")).thenReturn(false);
        when(jwtService.extractTokenType("refresh-token")).thenReturn("refresh");
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(storedToken));

        assertThatThrownBy(() -> authenticationService.refresh(new RefreshTokenRequest("refresh-token")))
                .isInstanceOf(InvalidJwtException.class)
                .hasMessage("Refresh token is expired or revoked");

        verify(refreshTokenRepository).save(storedToken);
    }

    @Test
    void logoutShouldRevokeMatchingRefreshTokenWithoutExposingRawToken() {
        RefreshToken storedToken = new RefreshToken();
        storedToken.setTokenHash("hash");
        storedToken.setExpiresAt(Instant.now().plusSeconds(300));
        storedToken.setRevoked(false);

        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(storedToken));

        authenticationService.logout(new RefreshTokenRequest("refresh-token"));

        assertThat(storedToken.isRevoked()).isTrue();
        verify(refreshTokenRepository).save(storedToken);
    }
}
