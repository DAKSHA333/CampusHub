package com.campushub.events.dto;

import com.campushub.events.entity.EventRsvpStatus;
import com.campushub.events.entity.EventStatus;

import java.time.Instant;
import java.time.OffsetDateTime;

/**
 * Event response with safe RSVP summary information.
 */
public record EventResponse(
        Long id,
        String title,
        String description,
        String location,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        Integer capacity,
        String organizerName,
        EventStatus status,
        long rsvpCount,
        Integer remainingCapacity,
        EventRsvpStatus currentUserRsvpStatus,
        Instant createdAt,
        Instant updatedAt
) {
}
