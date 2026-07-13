package com.campushub.placement.dto;

/**
 * Helpful vote state for a placement entry.
 *
 * @param entryId placement entry identifier
 * @param helpfulCount total helpful votes
 * @param votedByCurrentUser whether the current authenticated user has voted
 */
public record HelpfulVoteResponse(
        Long entryId,
        long helpfulCount,
        boolean votedByCurrentUser
) {
}
