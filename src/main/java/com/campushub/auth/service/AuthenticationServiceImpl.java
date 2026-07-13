package com.campushub.auth.service;

import com.campushub.auth.dto.AuthenticationResponse;
import com.campushub.auth.dto.LoginRequest;
import com.campushub.auth.dto.RefreshTokenRequest;
import com.campushub.auth.dto.RegisterRequest;
import com.campushub.auth.entity.RefreshToken;
import com.campushub.auth.entity.Role;
import com.campushub.auth.exception.DuplicateEmailException;
import com.campushub.auth.exception.InvalidCredentialsException;
import com.campushub.auth.exception.InvalidJwtException;
import com.campushub.auth.security.JwtService;
import com.campushub.auth.security.UserPrincipal;
import com.campushub.auth.repository.RefreshTokenRepository;
import com.campushub.exception.BusinessException;
import com.campushub.user.dto.UserResponse;
import com.campushub.user.entity.User;
import com.campushub.user.mapper.UserMapper;
import com.campushub.user.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

/**
 * Default authentication service implementation.
 */
@Service
@Transactional
public class AuthenticationServiceImpl implements AuthenticationService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserMapper userMapper;

    /**
     * Creates the service.
     *
     * @param userRepository user repository
     * @param refreshTokenRepository refresh token repository
     * @param passwordEncoder password encoder
     * @param authenticationManager authentication manager
     * @param jwtService JWT service
     * @param userMapper user mapper
     */
    public AuthenticationServiceImpl(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            UserMapper userMapper
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userMapper = userMapper;
    }

    @Override
    public AuthenticationResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateEmailException("Email is already registered");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setPhone(request.phone());
        user.setDepartment(request.department());
        user.setYear(request.year());
        user.setRole(Role.STUDENT);
        user.setVerified(false);
        user.setEnabled(true);

        User savedUser = userRepository.save(user);
        UserPrincipal principal = new UserPrincipal(savedUser);

        String accessToken = jwtService.generateAccessToken(principal, savedUser.getRole());
        String refreshToken = jwtService.generateRefreshToken(principal, savedUser.getRole());
        persistRefreshToken(savedUser, refreshToken);

        return new AuthenticationResponse(
                accessToken,
                refreshToken,
                "Bearer",
                jwtService.getAccessTokenTtlSeconds(),
                userMapper.toResponse(savedUser)
        );
    }

    @Override
    public AuthenticationResponse login(LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(normalizeEmail(request.email()), request.password()));

            UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
            User user = userRepository.findByEmailIgnoreCase(principal.getUsername())
                    .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));

            refreshTokenRepository.deleteByUser_Id(user.getId());

            String accessToken = jwtService.generateAccessToken(principal, user.getRole());
            String refreshToken = jwtService.generateRefreshToken(principal, user.getRole());
            persistRefreshToken(user, refreshToken);

            return new AuthenticationResponse(
                    accessToken,
                    refreshToken,
                    "Bearer",
                    jwtService.getAccessTokenTtlSeconds(),
                    userMapper.toResponse(user)
            );
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new InvalidCredentialsException("Invalid email or password");
        }
    }

    @Override
    public AuthenticationResponse refresh(RefreshTokenRequest request) {
        String token = request.refreshToken();

        if (jwtService.isTokenExpired(token) || !"refresh".equalsIgnoreCase(jwtService.extractTokenType(token))) {
            throw new InvalidJwtException("Refresh token is invalid");
        }

        String tokenHash = hashToken(token);
        RefreshToken storedToken = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new InvalidJwtException("Refresh token is revoked"));

        if (storedToken.isRevoked() || storedToken.getExpiresAt().isBefore(Instant.now())) {
            storedToken.setRevoked(true);
            refreshTokenRepository.save(storedToken);
            throw new InvalidJwtException("Refresh token is expired or revoked");
        }

        User user = storedToken.getUser();
        if (!user.isEnabled()) {
            storedToken.setRevoked(true);
            refreshTokenRepository.save(storedToken);
            throw new InvalidJwtException("Refresh token is revoked");
        }
        UserPrincipal principal = new UserPrincipal(user);

        storedToken.setRevoked(true);
        refreshTokenRepository.save(storedToken);

        String newAccessToken = jwtService.generateAccessToken(principal, user.getRole());
        String newRefreshToken = jwtService.generateRefreshToken(principal, user.getRole());
        persistRefreshToken(user, newRefreshToken);

        return new AuthenticationResponse(
                newAccessToken,
                newRefreshToken,
                "Bearer",
                jwtService.getAccessTokenTtlSeconds(),
                userMapper.toResponse(user)
        );
    }

    @Override
    public void logout(RefreshTokenRequest request) {
        String tokenHash = hashToken(request.refreshToken());
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(refreshToken -> {
            refreshToken.setRevoked(true);
            refreshTokenRepository.save(refreshToken);
        });
    }

    @Override
    public long getRefreshTokenTtlSeconds() {
        return jwtService.getRefreshTokenTtlSeconds();
    }

    private void persistRefreshToken(User user, String refreshToken) {
        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(hashToken(refreshToken));
        token.setExpiresAt(Instant.now().plusSeconds(jwtService.getRefreshTokenTtlSeconds()));
        token.setRevoked(false);
        refreshTokenRepository.save(token);
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Unable to hash refresh token", exception);
        }
    }
}
