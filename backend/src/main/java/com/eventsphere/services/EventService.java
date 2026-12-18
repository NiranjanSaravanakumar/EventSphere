package com.eventsphere.services;

import com.eventsphere.dto.EventDTOs.*;
import com.eventsphere.entities.Event;
import com.eventsphere.entities.Registration;
import com.eventsphere.entities.User;
import com.eventsphere.repositories.EventRepository;
import com.eventsphere.repositories.RegistrationRepository;
import com.eventsphere.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class EventService {

    @Autowired private EventRepository       eventRepository;
    @Autowired private UserRepository        userRepository;
    @Autowired private RegistrationRepository registrationRepository;

    // ── Public: all upcoming events ──────────────────────────────────────────
    @Transactional(readOnly = true)
    public List<EventResponse> getAllFutureEvents() {
        return eventRepository
                .findByDateAfterAndIsDeletedFalseOrderByDateAsc(LocalDateTime.now())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // ── Organizer: events by logged-in user ───────────────────────────────────
    @Transactional(readOnly = true)
    public List<EventResponse> getEventsByOrganizerEmail(String email) {
        User organizer = findUser(email);
        return eventRepository.findByOrganizerAndIsDeletedFalse(organizer)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // ── Get single event ──────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public EventResponse getById(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Event not found: " + id));
        return toResponse(event);
    }

    // ── Create event ──────────────────────────────────────────────────────────
    @Transactional
    public EventResponse createEvent(EventRequest request, String organizerEmail) {
        User organizer = findUser(organizerEmail);

        LocalDateTime regStart = resolveRegistrationStart(request.registrationStart(), null);
        LocalDateTime regEnd = resolveRegistrationEnd(request.registrationEnd(), request.date());

        Event event = Event.builder()
                .title(request.title())
                .description(request.description())
                .date(request.date())
                .location(request.location())
                .capacity(request.capacity())
                .organizer(organizer)
                // eventCode — use provided value or let @PrePersist auto-generate
                .eventCode(request.eventCode())
                .registrationStart(regStart)
                .registrationEnd(regEnd)
                .build();

        return toResponse(eventRepository.save(event));
    }

    // ── Update event ──────────────────────────────────────────────────────────
    @Transactional
    public EventResponse updateEvent(Long id, EventRequest request, String requesterEmail) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Event not found: " + id));

        // Admins bypass ownership check — they can update any event
        if (!isAdmin() && !event.getOrganizer().getEmail().equals(requesterEmail)) {
            throw new AccessDeniedException("You are not the organizer of this event.");
        }

        event.setTitle(request.title());
        event.setDescription(request.description());
        event.setDate(request.date());
        event.setLocation(request.location());
        event.setCapacity(request.capacity());
        event.setRegistrationStart(resolveRegistrationStart(request.registrationStart(), event.getRegistrationStart()));
        event.setRegistrationEnd(resolveRegistrationEnd(request.registrationEnd(), request.date()));
        // Allow manual override of the code; keep existing code if not supplied
        if (request.eventCode() != null && !request.eventCode().isBlank()) {
            event.setEventCode(request.eventCode().toUpperCase());
        }

        return toResponse(eventRepository.save(event));
    }

    // ── Delete event ──────────────────────────────────────────────────────────
    @Transactional
    public void deleteEvent(Long id, String requesterEmail) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Event not found: " + id));

        // Admins bypass ownership check — they can delete any event
        if (!isAdmin() && !event.getOrganizer().getEmail().equals(requesterEmail)) {
            throw new AccessDeniedException("You are not the organizer of this event.");
        }

        event.setDeleted(true);
        eventRepository.save(event);
    }

    /**
     * Resolve optional registration start; defaults to now when omitted so registration opens immediately.
     */
    private LocalDateTime resolveRegistrationStart(LocalDateTime requested, LocalDateTime existing) {
        if (requested != null) {
            return requested;
        }
        LocalDateTime now = LocalDateTime.now();
        return (existing != null && existing.isBefore(now)) ? existing : now;
    }

    /**
     * Resolve optional registration end; defaults to the event date (end of day if time was omitted).
     */
    private LocalDateTime resolveRegistrationEnd(LocalDateTime requested, LocalDateTime eventDate) {
        if (requested != null) {
            return requested;
        }
        if (eventDate.toLocalTime().equals(LocalTime.MIDNIGHT)) {
            return eventDate.toLocalDate().atTime(23, 59, 59);
        }
        return eventDate;
    }

    // ── Mapper ────────────────────────────────────────────────────────────────
    private EventResponse toResponse(Event e) {
        // Count only REGISTERED + CHECKED_IN — cancelled seats must not inflate the total
        long activeSeatsTaken = registrationRepository
                .countByEventAndStatusNot(e, Registration.Status.CANCELLED);
        long availableSeats = Math.max(0, e.getCapacity() - activeSeatsTaken);
        return new EventResponse(
                e.getId(),
                e.getTitle(),
                e.getDescription(),
                e.getDate(),
                e.getLocation(),
                e.getCapacity(),
                e.getOrganizer().getId(),
                e.getOrganizer().getName(),
                activeSeatsTaken,   // registeredCount = active seats only (no cancelled)
                e.getCreatedAt(),
                e.getEventCode(),
                e.getRegistrationStart(),
                e.getRegistrationEnd(),
                availableSeats,
                e.isDeleted()
        );
    }

    // ── Get ALL events (Admin only) ───────────────────────────────────────────
    @Transactional(readOnly = true)
    public List<EventResponse> getAllEvents() {
        return eventRepository.findAll().stream().map(this::toResponse).toList();
    }

    // ── Helper: is current caller an Admin? ────────────────────────────────────
    private boolean isAdmin() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().contains(
                new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + email));
    }
}
