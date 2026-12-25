package io.stagetrack.notification;

import io.stagetrack.common.domain.Page;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.security.Principal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
class NotificationController {
    private final NotificationService notifications;

    NotificationController(NotificationService notifications) { this.notifications = notifications; }

    @GetMapping
    Page<Notification> list(Principal user, @RequestParam Map<String,String> params) {
        return notifications.list(UUID.fromString(user.getName()),params);
    }

    @GetMapping("/unread-count")
    Map<String,Long> count(Principal user) {
        return Map.of("count",notifications.count(UUID.fromString(user.getName())));
    }

    @PatchMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void read(Principal user, @PathVariable UUID id) {
        notifications.read(UUID.fromString(user.getName()),id);
    }

    @PatchMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void readAll(Principal user) {
        notifications.read(UUID.fromString(user.getName()),null);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(Principal user, @PathVariable UUID id) {
        notifications.delete(UUID.fromString(user.getName()),id);
    }

    record Preferences(@NotNull Boolean emailEnabled) {}

    @GetMapping("/preferences")
    Preferences preferences(Principal user) {
        return new Preferences(notifications.enabled(UUID.fromString(user.getName())));
    }

    @PatchMapping("/preferences")
    Preferences update(Principal user, @Valid @RequestBody Preferences preferences) {
        notifications.preferences(UUID.fromString(user.getName()),preferences.emailEnabled());
        return preferences;
    }
}
