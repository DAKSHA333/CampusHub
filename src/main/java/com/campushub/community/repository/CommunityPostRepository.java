package com.campushub.community.repository;

import com.campushub.community.entity.CommunityContentStatus;
import com.campushub.community.entity.CommunityPost;
import com.campushub.community.entity.CommunityPostType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface CommunityPostRepository extends JpaRepository<CommunityPost, Long> {

    @EntityGraph(attributePaths = "anonymousSession")
    Optional<CommunityPost> findByPublicIdAndStatus(UUID publicId, CommunityContentStatus status);

    @EntityGraph(attributePaths = "anonymousSession")
    Optional<CommunityPost> findByPublicId(UUID publicId);

    @EntityGraph(attributePaths = "anonymousSession")
    Page<CommunityPost> findByStatus(CommunityContentStatus status, Pageable pageable);

    @EntityGraph(attributePaths = "anonymousSession")
    Page<CommunityPost> findByStatusAndType(CommunityContentStatus status, CommunityPostType type, Pageable pageable);

    @Query("select p from CommunityPost p join fetch p.anonymousSession where p.id = :id")
    Optional<CommunityPost> findByIdWithAuthor(Long id);

    boolean existsByPublicIdAndStatus(UUID publicId, CommunityContentStatus status);
}
