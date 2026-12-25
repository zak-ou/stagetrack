package io.stagetrack.calendar;

import com.fasterxml.jackson.databind.node.ObjectNode;
import io.stagetrack.common.domain.Page;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.security.Principal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/events")
class EventController {
    private final EventRepository events;
    private final EventService service;

    EventController(EventRepository events, EventService service) {
        this.events = events;
        this.service = service;
    }

    @GetMapping
    Page<CalendarEvent> list(Principal user, @RequestParam Map<String,String> params) {
        return events.list(UUID.fromString(user.getName()),params);
    }

    @GetMapping("/deadlines")
    Page<EventRepository.Deadline> deadlines(Principal user, @RequestParam Map<String,String> params) {
        return events.deadlines(UUID.fromString(user.getName()),params);
    }

    @GetMapping("/{id}")
    CalendarEvent get(Principal user, @PathVariable UUID id) {
        return events.get(UUID.fromString(user.getName()),id,false);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CalendarEvent create(Principal user, @RequestBody ObjectNode body) {
        return service.save(UUID.fromString(user.getName()),null,body);
    }

    @PatchMapping("/{id}")
    CalendarEvent update(Principal user, @PathVariable UUID id, @RequestBody ObjectNode body) {
        return service.save(UUID.fromString(user.getName()),id,body);
    }

    record Change(@NotNull CalendarEvent.Status status) {}

    @PatchMapping("/{id}/status")
    CalendarEvent status(Principal user, @PathVariable UUID id, @Valid @RequestBody Change change) {
        service.status(UUID.fromString(user.getName()),id,change.status(),false);
        return get(user,id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(Principal user, @PathVariable UUID id) {
        service.status(UUID.fromString(user.getName()),id,CalendarEvent.Status.CANCELLED,true);
    }
}
