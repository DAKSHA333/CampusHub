package com.campushub.community.repository;

import com.campushub.community.entity.AnonymousSession;
import com.campushub.community.entity.CommunityPollVote;
import com.campushub.community.entity.CommunityPost;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CommunityPollVoteRepository extends JpaRepository<CommunityPollVote, Long> {

    boolean existsByPostAndAnonymousSession(CommunityPost post, AnonymousSession anonymousSession);

    Optional<CommunityPollVote> findByPostAndAnonymousSession(CommunityPost post, AnonymousSession anonymousSession);
}
