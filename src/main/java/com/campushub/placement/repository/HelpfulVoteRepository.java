package com.campushub.placement.repository;

import com.campushub.placement.entity.HelpfulVote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Persistence access for placement entry helpful votes.
 */
public interface HelpfulVoteRepository extends JpaRepository<HelpfulVote, Long> {

    /**
     * Checks whether a user has voted for an entry.
     *
     * @param userId user identifier
     * @param placementEntryId placement entry identifier
     * @return true when a vote exists
     */
    boolean existsByUser_IdAndPlacementEntry_Id(Long userId, Long placementEntryId);

    /**
     * Finds a user's vote for an entry.
     *
     * @param userId user identifier
     * @param placementEntryId placement entry identifier
     * @return vote if present
     */
    Optional<HelpfulVote> findByUser_IdAndPlacementEntry_Id(Long userId, Long placementEntryId);

    /**
     * Counts votes for an entry.
     *
     * @param placementEntryId placement entry identifier
     * @return helpful vote count
     */
    long countByPlacementEntry_Id(Long placementEntryId);
}
