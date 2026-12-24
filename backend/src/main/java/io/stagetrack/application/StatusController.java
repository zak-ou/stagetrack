package io.stagetrack.application;

import jakarta.validation.Valid;
import java.security.Principal;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/applications/{id}")
class StatusController {
    private final StatusHistory history;

    StatusController(StatusHistory history) {
        this.history = history;
    }

    @PatchMapping("/status")
    Application change(Principal principal, @PathVariable UUID id, @Valid @RequestBody StatusHistory.Change change) {
        return history.change(UUID.fromString(principal.getName()),id,change);
    }

    @GetMapping("/history")
    List<ApplicationStatusHistory> list(Principal principal, @PathVariable UUID id) {
        return history.history(UUID.fromString(principal.getName()),id);
    }
}
