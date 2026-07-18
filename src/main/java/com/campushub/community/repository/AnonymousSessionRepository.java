package com.campushub.community.repository;

import com.campushub.community.entity.AnonymousSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AnonymousSessionRepository extends JpaRepository<AnonymousSession, Long> {

    Optional<AnonymousSession> findByTokenHash(String tokenHash);

    boolean existsByDisplayNameIgnoreCase(String displayName);

    Optional<AnonymousSession> findByPublicId(UUID publicId);
}
