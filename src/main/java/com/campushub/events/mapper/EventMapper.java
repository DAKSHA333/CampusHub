package com.campushub.events.mapper;

import com.campushub.events.dto.EventResponse;
import com.campushub.events.dto.EventRsvpResponse;
import com.campushub.events.entity.Event;
import com.campushub.events.entity.EventRsvp;
import com.campushub.events.entity.EventRsvpStatus;
import org.springframework.stereotype.Component;

/**
 * Maps event entities to response DTOs.
 */
@Component
public class EventMapper {

    public EventResponse toResponse(Event event, long rsvpCount, EventRsvpStatus currentUserRsvpStatus) {
        Integer remainingCapacity = event.getCapacity() == null ? null : Math.max(0, event.getCapacity() - Math.toIntExact(rsvpCount));
        return new EventResponse(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getLocation(),
                event.getStartsAt(),
                event.getEndsAt(),
                event.getCapacity(),
                event.getOrganizer().getFullName(),
                event.getStatus(),
                rsvpCount,
                remainingCapacity,
                currentUserRsvpStatus,
                event.getCreatedAt(),
                event.getUpdatedAt()
        );
    }

    public EventRsvpResponse toRsvpResponse(EventRsvp rsvp) {
        return new EventRsvpResponse(
                rsvp.getId(),
                rsvp.getEvent().getId(),
                rsvp.getUser().getFullName(),
                rsvp.getStatus(),
                rsvp.getCreatedAt()
        );
    }
}
