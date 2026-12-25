package io.stagetrack.notification;

import java.time.Instant;
import java.util.UUID;

public record Notification(UUID id, UUID userId, Type type, String title, String message,
    UUID relatedResourceId, String relatedResourceType, Instant readAt, Instant createdAt) {
    enum Type { INTERVIEW_REMINDER, FOLLOW_UP_REMINDER, DEADLINE_REMINDER, SYSTEM }
}
