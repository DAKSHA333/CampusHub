package com.campushub.events.repository;

import com.campushub.events.entity.EventRsvp;
import com.campushub.events.entity.EventRsvpStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Persistence access for event RSVPs.
 */
public interface EventRsvpRepository extends JpaRepository<EventRsvp, Long> {

    Optional<EventRsvp> findByEventIdAndUserId(Long eventId, Long userId);

    long countByEventIdAndStatus(Long eventId, EventRsvpStatus status);

    @EntityGraph(attributePaths = {"user", "event"})
    Page<EventRsvp> findByEventId(Long eventId, Pageable pageable);
}
