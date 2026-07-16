package com.campushub.events.controller;

import com.campushub.common.ApiResponse;
import com.campushub.common.PageResponse;
import com.campushub.events.dto.CreateEventRequest;
import com.campushub.events.dto.EventResponse;
import com.campushub.events.dto.EventRsvpResponse;
import com.campushub.events.dto.UpdateEventRequest;
import com.campushub.events.entity.EventStatus;
import com.campushub.events.service.EventService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;

/**
 * Campus event endpoints.
 */
@Validated
@RestController
@RequestMapping("/api/v1")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @Operation(summary = "List events", description = "Lists scheduled events by default, with optional filters.")
    @GetMapping("/events")
    public ResponseEntity<ApiResponse<PageResponse<EventResponse>>> list(
            @RequestParam(required = false) OffsetDateTime from,
            @RequestParam(required = false) OffsetDateTime to,
            @RequestParam(required = false) EventStatus status,
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(defaultValue = "" + EventService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + EventService.DEFAULT_SIZE) @Min(1) @Max(EventService.MAX_SIZE) int size,
            @AuthenticationPrincipal UserDetails principal
    ) {
        String email = principal == null ? null : principal.getUsername();
        return ResponseEntity.ok(ApiResponse.success("Events retrieved successfully",
                PageResponse.from(eventService.list(from, to, status, search, page, size, email))));
    }

    @GetMapping("/events/{id}")
    public ResponseEntity<ApiResponse<EventResponse>> get(@PathVariable @Min(1) Long id, @AuthenticationPrincipal UserDetails principal) {
        String email = principal == null ? null : principal.getUsername();
        return ResponseEntity.ok(ApiResponse.success("Event retrieved successfully", eventService.get(id, email)));
    }

    @PostMapping("/events")
    public ResponseEntity<ApiResponse<EventResponse>> create(@Valid @RequestBody CreateEventRequest request, @AuthenticationPrincipal UserDetails principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Event created successfully", eventService.create(request, principal.getUsername())));
    }

    @PutMapping("/events/{id}")
    public ResponseEntity<ApiResponse<EventResponse>> update(
            @PathVariable @Min(1) Long id,
            @Valid @RequestBody UpdateEventRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("Event updated successfully", eventService.update(id, request, principal.getUsername())));
    }

    @DeleteMapping("/events/{id}")
    public ResponseEntity<ApiResponse<Void>> cancel(@PathVariable @Min(1) Long id, @AuthenticationPrincipal UserDetails principal) {
        eventService.cancel(id, principal.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Event cancelled successfully"));
    }

    @PostMapping("/events/{id}/rsvps")
    public ResponseEntity<ApiResponse<EventResponse>> rsvp(@PathVariable @Min(1) Long id, @AuthenticationPrincipal UserDetails principal) {
        return ResponseEntity.ok(ApiResponse.success("RSVP saved successfully", eventService.rsvp(id, principal.getUsername())));
    }

    @DeleteMapping("/events/{id}/rsvps/me")
    public ResponseEntity<ApiResponse<EventResponse>> cancelRsvp(@PathVariable @Min(1) Long id, @AuthenticationPrincipal UserDetails principal) {
        return ResponseEntity.ok(ApiResponse.success("RSVP cancelled successfully", eventService.cancelRsvp(id, principal.getUsername())));
    }

    @GetMapping("/events/{id}/rsvps")
    public ResponseEntity<ApiResponse<PageResponse<EventRsvpResponse>>> rsvps(
            @PathVariable @Min(1) Long id,
            @RequestParam(defaultValue = "" + EventService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + EventService.DEFAULT_SIZE) @Min(1) @Max(EventService.MAX_SIZE) int size,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("Event RSVPs retrieved successfully",
                PageResponse.from(eventService.rsvps(id, page, size, principal.getUsername()))));
    }

    @GetMapping("/users/me/events")
    public ResponseEntity<ApiResponse<PageResponse<EventResponse>>> myEvents(
            @RequestParam(defaultValue = "" + EventService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + EventService.DEFAULT_SIZE) @Min(1) @Max(EventService.MAX_SIZE) int size,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("My events retrieved successfully",
                PageResponse.from(eventService.myEvents(principal.getUsername(), page, size))));
    }
}
