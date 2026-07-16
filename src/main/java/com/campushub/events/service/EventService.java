package com.campushub.events.service;

import com.campushub.auth.entity.Role;
import com.campushub.events.dto.CreateEventRequest;
import com.campushub.events.dto.EventResponse;
import com.campushub.events.dto.EventRsvpResponse;
import com.campushub.events.dto.UpdateEventRequest;
import com.campushub.events.entity.Event;
import com.campushub.events.entity.EventRsvp;
import com.campushub.events.entity.EventRsvpStatus;
import com.campushub.events.entity.EventStatus;
import com.campushub.events.mapper.EventMapper;
import com.campushub.events.repository.EventRepository;
import com.campushub.events.repository.EventRsvpRepository;
import com.campushub.exception.BusinessException;
import com.campushub.exception.ForbiddenException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.features.FeatureFlagService;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import com.campushub.user.service.VerifiedAccountGuard;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/**
 * Event and RSVP workflows.
 */
@Service
public class EventService {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 12;
    public static final int MAX_SIZE = 50;

    private final EventRepository eventRepository;
    private final EventRsvpRepository eventRsvpRepository;
    private final UserRepository userRepository;
    private final VerifiedAccountGuard verifiedAccountGuard;
    private final FeatureFlagService featureFlagService;
    private final EventMapper eventMapper;

    public EventService(
            EventRepository eventRepository,
            EventRsvpRepository eventRsvpRepository,
            UserRepository userRepository,
            VerifiedAccountGuard verifiedAccountGuard,
            FeatureFlagService featureFlagService,
            EventMapper eventMapper
    ) {
        this.eventRepository = eventRepository;
        this.eventRsvpRepository = eventRsvpRepository;
        this.userRepository = userRepository;
        this.verifiedAccountGuard = verifiedAccountGuard;
        this.featureFlagService = featureFlagService;
        this.eventMapper = eventMapper;
    }

    @Transactional(readOnly = true)
    public Page<EventResponse> list(OffsetDateTime from, OffsetDateTime to, EventStatus status, String search, int page, int size, String email) {
        featureFlagService.requireEvents();
        User current = email == null ? null : userRepository.findByEmailIgnoreCase(email).orElse(null);
        PageRequest pageable = PageRequest.of(page, size, Sort.by("startsAt").ascending().and(Sort.by("id")));
        return eventRepository.search(from, to, status, normalize(search), pageable)
                .map(event -> toResponse(event, current));
    }

    @Transactional(readOnly = true)
    public EventResponse get(Long id, String email) {
        featureFlagService.requireEvents();
        User current = email == null ? null : userRepository.findByEmailIgnoreCase(email).orElse(null);
        Event event = eventRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        return toResponse(event, current);
    }

    @Transactional
    public EventResponse create(CreateEventRequest request, String email) {
        featureFlagService.requireEvents();
        User user = currentUser(email);
        verifiedAccountGuard.requireVerified(user);
        validateTimeRange(request.startsAt(), request.endsAt());
        Event event = new Event();
        apply(event, request.title(), request.description(), request.location(), request.startsAt(), request.endsAt(), request.capacity());
        event.setOrganizer(user);
        event.setStatus(EventStatus.SCHEDULED);
        return toResponse(eventRepository.save(event), user);
    }

    @Transactional
    public EventResponse update(Long id, UpdateEventRequest request, String email) {
        featureFlagService.requireEvents();
        User user = currentUser(email);
        verifiedAccountGuard.requireVerified(user);
        Event event = eventRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        ensureCanModify(event, user);
        validateTimeRange(request.startsAt(), request.endsAt());
        apply(event, request.title(), request.description(), request.location(), request.startsAt(), request.endsAt(), request.capacity());
        return toResponse(event, user);
    }

    @Transactional
    public void cancel(Long id, String email) {
        featureFlagService.requireEvents();
        User user = currentUser(email);
        verifiedAccountGuard.requireVerified(user);
        Event event = eventRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        ensureCanModify(event, user);
        event.setStatus(EventStatus.CANCELLED);
    }

    @Transactional
    public EventResponse rsvp(Long id, String email) {
        featureFlagService.requireEvents();
        User user = currentUser(email);
        verifiedAccountGuard.requireVerified(user);
        Event event = eventRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        ensureRsvpAllowed(event);
        long going = eventRsvpRepository.countByEventIdAndStatus(id, EventRsvpStatus.GOING);
        EventRsvp rsvp = eventRsvpRepository.findByEventIdAndUserId(id, user.getId()).orElseGet(EventRsvp::new);
        if (rsvp.getId() == null || rsvp.getStatus() != EventRsvpStatus.GOING) {
            if (event.getCapacity() != null && going >= event.getCapacity()) {
                throw new BusinessException("Event is full");
            }
        }
        rsvp.setEvent(event);
        rsvp.setUser(user);
        rsvp.setStatus(EventRsvpStatus.GOING);
        eventRsvpRepository.save(rsvp);
        return toResponse(event, user);
    }

    @Transactional
    public EventResponse cancelRsvp(Long id, String email) {
        featureFlagService.requireEvents();
        User user = currentUser(email);
        verifiedAccountGuard.requireVerified(user);
        Event event = eventRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        EventRsvp rsvp = eventRsvpRepository.findByEventIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("RSVP not found"));
        rsvp.setStatus(EventRsvpStatus.CANCELLED);
        return toResponse(event, user);
    }

    @Transactional(readOnly = true)
    public Page<EventRsvpResponse> rsvps(Long id, int page, int size, String email) {
        featureFlagService.requireEvents();
        User user = currentUser(email);
        Event event = eventRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        ensureCanModify(event, user);
        return eventRsvpRepository.findByEventId(id, PageRequest.of(page, size, Sort.by("createdAt").descending()))
                .map(eventMapper::toRsvpResponse);
    }

    @Transactional(readOnly = true)
    public Page<EventResponse> myEvents(String email, int page, int size) {
        featureFlagService.requireEvents();
        User user = currentUser(email);
        return eventRepository.findByOrganizerId(user.getId(), PageRequest.of(page, size, Sort.by("startsAt").descending()))
                .map(event -> toResponse(event, user));
    }

    private EventResponse toResponse(Event event, User current) {
        long rsvpCount = eventRsvpRepository.countByEventIdAndStatus(event.getId(), EventRsvpStatus.GOING);
        EventRsvpStatus currentStatus = current == null ? null : eventRsvpRepository.findByEventIdAndUserId(event.getId(), current.getId())
                .map(EventRsvp::getStatus)
                .orElse(null);
        return eventMapper.toResponse(event, rsvpCount, currentStatus);
    }

    private void apply(Event event, String title, String description, String location, OffsetDateTime startsAt, OffsetDateTime endsAt, Integer capacity) {
        event.setTitle(trim(title));
        event.setDescription(normalize(description));
        event.setLocation(trim(location));
        event.setStartsAt(startsAt);
        event.setEndsAt(endsAt);
        event.setCapacity(capacity);
    }

    private void ensureRsvpAllowed(Event event) {
        if (event.getStatus() != EventStatus.SCHEDULED) {
            throw new BusinessException("Event is not accepting RSVPs");
        }
        if (!event.getStartsAt().isAfter(OffsetDateTime.now())) {
            throw new BusinessException("Event has already started");
        }
    }

    private void ensureCanModify(Event event, User user) {
        if (event.getOrganizer().getId().equals(user.getId()) || user.getRole() == Role.ADMIN || user.getRole() == Role.MODERATOR) {
            return;
        }
        throw new ForbiddenException("Only the organizer, moderator, or admin may modify this event");
    }

    private void validateTimeRange(OffsetDateTime startsAt, OffsetDateTime endsAt) {
        if (!endsAt.isAfter(startsAt)) {
            throw new BusinessException("Event end time must be after start time");
        }
    }

    private User currentUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private String normalize(String value) {
        String trimmed = value == null ? null : value.trim();
        return trimmed == null || trimmed.isBlank() ? null : trimmed;
    }

    private String trim(String value) {
        return value.trim();
    }
}
