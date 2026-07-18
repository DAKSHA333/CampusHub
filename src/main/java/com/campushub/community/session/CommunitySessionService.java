package com.campushub.community.session;

import com.campushub.community.dto.CommunitySessionResponse;
import com.campushub.community.dto.CommunitySessionStatusResponse;
import com.campushub.community.entity.AnonymousSession;
import com.campushub.community.entity.AnonymousSessionStatus;
import com.campushub.community.repository.AnonymousSessionRepository;
import com.campushub.exception.BusinessException;
import com.campushub.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class CommunitySessionService {

    private final AnonymousSessionRepository anonymousSessionRepository;
    private final CommunityTokenService tokenService;
    private final DisplayNameGenerator displayNameGenerator;
    private final CommunitySessionProperties properties;

    public CommunitySessionService(
            AnonymousSessionRepository anonymousSessionRepository,
            CommunityTokenService tokenService,
            DisplayNameGenerator displayNameGenerator,
            CommunitySessionProperties properties
    ) {
        this.anonymousSessionRepository = anonymousSessionRepository;
        this.tokenService = tokenService;
        this.displayNameGenerator = displayNameGenerator;
        this.properties = properties;
    }

    @Transactional
    public CommunitySessionResponse create(String ip, String userAgent) {
        String token = tokenService.generateToken();
        Instant now = Instant.now();
        AnonymousSession session = new AnonymousSession();
        session.setPublicId(UUID.randomUUID());
        session.setTokenHash(tokenService.hashToken(token));
        session.setDisplayName(displayNameGenerator.generate());
        session.setAvatarSeed(UUID.randomUUID().toString());
        session.setStatus(AnonymousSessionStatus.ACTIVE);
        session.setExpiresAt(now.plus(properties.getTtl()));
        session.setCreatedIpHash(tokenService.hashContext(ip));
        session.setUserAgentHash(tokenService.hashContext(userAgent));
        AnonymousSession saved = anonymousSessionRepository.saveAndFlush(session);
        return new CommunitySessionResponse(token, saved.getPublicId(), saved.getDisplayName(), saved.getAvatarSeed(), saved.getExpiresAt());
    }

    @Transactional
    public CommunitySessionResponse rotate(CommunityPrincipal principal) {
        AnonymousSession session = requireSession(principal);
        validateUsable(session);
        String token = tokenService.generateToken();
        session.setTokenHash(tokenService.hashToken(token));
        session.setLastSeenAt(Instant.now());
        AnonymousSession saved = anonymousSessionRepository.saveAndFlush(session);
        return new CommunitySessionResponse(token, saved.getPublicId(), saved.getDisplayName(), saved.getAvatarSeed(), saved.getExpiresAt());
    }

    @Transactional
    public void revoke(CommunityPrincipal principal) {
        AnonymousSession session = requireSession(principal);
        session.setStatus(AnonymousSessionStatus.REVOKED);
        session.setRevokedAt(Instant.now());
    }

    @Transactional(readOnly = true)
    public CommunitySessionStatusResponse current(CommunityPrincipal principal) {
        AnonymousSession session = requireSession(principal);
        validateUsable(session);
        return new CommunitySessionStatusResponse(session.getPublicId(), session.getDisplayName(), session.getAvatarSeed(), session.getExpiresAt());
    }

    @Transactional
    public AnonymousSession authenticate(String rawToken) {
        AnonymousSession session = anonymousSessionRepository.findByTokenHash(tokenService.hashToken(rawToken))
                .orElseThrow(() -> new BusinessException("COMMUNITY_SESSION_INVALID"));
        validateUsable(session);
        Instant now = Instant.now();
        if (session.getLastSeenAt().plus(properties.getLastSeenUpdateInterval()).isBefore(now)) {
            session.setLastSeenAt(now);
        }
        return session;
    }

    @Transactional(readOnly = true)
    public AnonymousSession requireSession(CommunityPrincipal principal) {
        if (principal == null) {
            throw new BusinessException("COMMUNITY_SESSION_REQUIRED");
        }
        return anonymousSessionRepository.findById(principal.sessionId())
                .orElseThrow(() -> new ResourceNotFoundException("COMMUNITY_SESSION_INVALID"));
    }

    public void validateUsable(AnonymousSession session) {
        if (session.getStatus() == AnonymousSessionStatus.REVOKED) {
            throw new BusinessException("COMMUNITY_SESSION_REVOKED");
        }
        if (session.getStatus() == AnonymousSessionStatus.BLOCKED) {
            throw new BusinessException("COMMUNITY_SESSION_INVALID");
        }
        if (session.getStatus() == AnonymousSessionStatus.EXPIRED || !session.getExpiresAt().isAfter(Instant.now())) {
            session.setStatus(AnonymousSessionStatus.EXPIRED);
            throw new BusinessException("COMMUNITY_SESSION_EXPIRED");
        }
    }
}
