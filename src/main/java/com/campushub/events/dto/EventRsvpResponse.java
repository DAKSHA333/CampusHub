package com.campushub.events.dto;

import com.campushub.events.entity.EventRsvpStatus;

import java.time.Instant;

/**
 * Organizer-visible RSVP response.
 */
public record EventRsvpResponse(Long id, Long eventId, String attendeeName, EventRsvpStatus status, Instant createdAt) {
}
