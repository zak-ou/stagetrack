package io.stagetrack.reminder;

import java.util.UUID;
import java.time.Instant;

public record Reminder(UUID id, UUID userId, UUID eventId, Instant remindAt, Channel channel, Status status,
                       Instant sentAt, int retryCount, Instant createdAt, Instant updatedAt) {
    public enum Channel { IN_APP, EMAIL }
    public enum Status { PENDING, PROCESSING, SENT, FAILED, CANCELLED }
}
