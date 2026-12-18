package com.eventsphere.controllers;

import com.eventsphere.dto.EventDTOs.*;
import com.eventsphere.services.EventService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/events")
public class EventController {

    @Autowired
    private EventService eventService;

    /**
     * GET /api/events/available
     * Public — list all upcoming events (attendee-facing; eventCode is present in
     * DTO
     * but the Attendee UI simply never renders it).
     */
    @GetMapping("/available")
    public ResponseEntity<List<EventResponse>> getAllUpcoming() {
        return ResponseEntity.ok(eventService.getAllFutureEvents());
    }

    /**
     * GET /api/events/{id}
     * Public — get a single event by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<EventResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.getById(id));
    }

    /**
     * POST /api/events
     * Organizer/Admin — create a new event.
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public ResponseEntity<?> create(
            @Valid @RequestBody EventRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            return ResponseEntity.ok(eventService.createEvent(request, userDetails.getUsername()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    /**
     * PUT /api/events/{id}
     * Admin (master override) OR the owning organizer — update an existing event.
     * Spring Security evaluates hasRole('ADMIN') first; on true the isOwner call is
     * skipped.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @eventSecurity.isOwner(#id, authentication.name)")
    public ResponseEntity<?> update(
            @PathVariable Long id,
            @Valid @RequestBody EventRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            return ResponseEntity.ok(eventService.updateEvent(id, request, userDetails.getUsername()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    /**
     * DELETE /api/events/{id}
     * Admin (master override) OR the owning organizer — delete an event.
     *
     * @PreAuthorize logic:
     *               1. hasRole('ADMIN') → TRUE → access granted immediately (Master
     *               Override).
     *               2. isOwner(...) → TRUE → organizer owns this event → allowed.
     *               3. Both FALSE → Spring Security emits 403 Forbidden.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @eventSecurity.isOwner(#id, authentication.name)")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        eventService.deleteEvent(id, userDetails.getUsername());
        return ResponseEntity.noContent().build();
    }
}
