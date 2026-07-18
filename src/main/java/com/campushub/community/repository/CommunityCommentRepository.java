package com.campushub.community.repository;

import com.campushub.community.entity.CommunityComment;
import com.campushub.community.entity.CommunityCommentStatus;
import com.campushub.community.entity.CommunityPost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CommunityCommentRepository extends JpaRepository<CommunityComment, Long> {

    @EntityGraph(attributePaths = {"anonymousSession", "parentComment"})
    Page<CommunityComment> findByPostAndStatus(CommunityPost post, CommunityCommentStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"anonymousSession", "post", "parentComment"})
    Optional<CommunityComment> findByPublicId(UUID publicId);

    boolean existsByPublicIdAndStatus(UUID publicId, CommunityCommentStatus status);
}
