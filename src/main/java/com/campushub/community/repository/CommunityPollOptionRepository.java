package com.campushub.community.repository;

import com.campushub.community.entity.CommunityPollOption;
import com.campushub.community.entity.CommunityPost;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommunityPollOptionRepository extends JpaRepository<CommunityPollOption, Long> {

    List<CommunityPollOption> findByPostOrderByDisplayOrderAsc(CommunityPost post);

    Optional<CommunityPollOption> findByPublicId(UUID publicId);
}
