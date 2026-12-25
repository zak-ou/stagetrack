package io.stagetrack.reminder;

import com.fasterxml.jackson.databind.node.ObjectNode;
import io.stagetrack.common.domain.Page;
import java.security.Principal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
class ReminderController {
    private final ReminderService service;

    ReminderController(ReminderService service) { this.service = service; }

    @GetMapping({"/events/{eventId}/reminders","/reminders"})
    Page<Reminder> list(Principal user, @PathVariable(required=false) UUID eventId, @RequestParam Map<String,String> params) {
        return service.list(UUID.fromString(user.getName()),eventId,params);
    }

    @PostMapping("/events/{eventId}/reminders")
    @ResponseStatus(HttpStatus.CREATED)
    Reminder create(Principal user, @PathVariable UUID eventId, @RequestBody ObjectNode body) {
        return service.create(UUID.fromString(user.getName()),eventId,body);
    }

    @PatchMapping("/reminders/{id}")
    Reminder update(Principal user, @PathVariable UUID id, @RequestBody ObjectNode body) {
        return service.update(UUID.fromString(user.getName()),id,body);
    }

    @DeleteMapping("/reminders/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancel(Principal user, @PathVariable UUID id) {
        service.cancel(UUID.fromString(user.getName()),id);
    }
}
