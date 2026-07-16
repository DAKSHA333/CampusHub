package com.campushub.placement.service;

import com.campushub.exception.ResourceNotFoundException;
import com.campushub.placement.dto.HelpfulVoteResponse;
import com.campushub.placement.entity.HelpfulVote;
import com.campushub.placement.entity.PlacementEntry;
import com.campushub.placement.repository.HelpfulVoteRepository;
import com.campushub.placement.repository.PlacementEntryRepository;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import com.campushub.user.service.VerifiedAccountGuard;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Helpful vote workflow for placement entries.
 */
@Service
public class HelpfulVoteService {

    private final HelpfulVoteRepository helpfulVoteRepository;
    private final PlacementEntryRepository placementEntryRepository;
    private final UserRepository userRepository;
    private final VerifiedAccountGuard verifiedAccountGuard;

    /**
     * Creates the service.
     *
     * @param helpfulVoteRepository helpful vote repository
     * @param placementEntryRepository placement entry repository
     * @param userRepository user repository
     * @param verifiedAccountGuard verified-account guard
     */
    public HelpfulVoteService(
            HelpfulVoteRepository helpfulVoteRepository,
            PlacementEntryRepository placementEntryRepository,
            UserRepository userRepository,
            VerifiedAccountGuard verifiedAccountGuard
    ) {
        this.helpfulVoteRepository = helpfulVoteRepository;
        this.placementEntryRepository = placementEntryRepository;
        this.userRepository = userRepository;
        this.verifiedAccountGuard = verifiedAccountGuard;
    }

    /**
     * Adds the current user's helpful vote, returning success even when the vote already exists.
     *
     * @param entryId placement entry identifier
     * @param authenticatedEmail authenticated principal email
     * @return helpful vote state
     */
    @Transactional
    public HelpfulVoteResponse addVote(Long entryId, String authenticatedEmail) {
        User user = currentUser(authenticatedEmail);
        verifiedAccountGuard.requireVerified(user);
        PlacementEntry entry = placementEntry(entryId);

        if (!helpfulVoteRepository.existsByUser_IdAndPlacementEntry_Id(user.getId(), entry.getId())) {
            try {
                HelpfulVote vote = new HelpfulVote();
                vote.setUser(user);
                vote.setPlacementEntry(entry);
                helpfulVoteRepository.saveAndFlush(vote);
            } catch (DataIntegrityViolationException exception) {
                if (!placementEntryRepository.existsById(entry.getId())) {
                    throw new ResourceNotFoundException("Placement entry not found");
                }
                // A concurrent duplicate insert is treated as idempotent success.
            }
        }

        return refreshCount(entry, user);
    }

    /**
     * Removes the current user's helpful vote, returning success even when no vote exists.
     *
     * @param entryId placement entry identifier
     * @param authenticatedEmail authenticated principal email
     * @return helpful vote state
     */
    @Transactional
    public HelpfulVoteResponse removeVote(Long entryId, String authenticatedEmail) {
        User user = currentUser(authenticatedEmail);
        verifiedAccountGuard.requireVerified(user);
        PlacementEntry entry = placementEntry(entryId);

        helpfulVoteRepository.findByUser_IdAndPlacementEntry_Id(user.getId(), entry.getId())
                .ifPresent(helpfulVoteRepository::delete);
        helpfulVoteRepository.flush();

        return refreshCount(entry, user);
    }

    /**
     * Gets public helpful vote state for an anonymous request.
     *
     * @param entryId placement entry identifier
     * @return helpful vote state
     */
    @Transactional(readOnly = true)
    public HelpfulVoteResponse getVoteState(Long entryId) {
        PlacementEntry entry = placementEntry(entryId);
        return new HelpfulVoteResponse(entry.getId(), helpfulVoteRepository.countByPlacementEntry_Id(entry.getId()), false);
    }

    /**
     * Gets helpful vote state for an authenticated request.
     *
     * @param entryId placement entry identifier
     * @param authenticatedEmail authenticated principal email
     * @return helpful vote state
     */
    @Transactional(readOnly = true)
    public HelpfulVoteResponse getVoteState(Long entryId, String authenticatedEmail) {
        PlacementEntry entry = placementEntry(entryId);
        if (authenticatedEmail == null) {
            return new HelpfulVoteResponse(entry.getId(), helpfulVoteRepository.countByPlacementEntry_Id(entry.getId()), false);
        }
        User user = currentUser(authenticatedEmail);
        long helpfulCount = helpfulVoteRepository.countByPlacementEntry_Id(entry.getId());
        boolean voted = helpfulVoteRepository.existsByUser_IdAndPlacementEntry_Id(user.getId(), entry.getId());
        return new HelpfulVoteResponse(entry.getId(), helpfulCount, voted);
    }

    private HelpfulVoteResponse refreshCount(PlacementEntry entry, User user) {
        long helpfulCount = helpfulVoteRepository.countByPlacementEntry_Id(entry.getId());
        entry.setHelpfulCount(Math.toIntExact(helpfulCount));
        placementEntryRepository.save(entry);
        return new HelpfulVoteResponse(entry.getId(), helpfulCount,
                helpfulVoteRepository.existsByUser_IdAndPlacementEntry_Id(user.getId(), entry.getId()));
    }

    private PlacementEntry placementEntry(Long entryId) {
        return placementEntryRepository.findById(entryId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement entry not found"));
    }

    private User currentUser(String authenticatedEmail) {
        return userRepository.findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }
}
