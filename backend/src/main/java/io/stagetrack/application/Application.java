package io.stagetrack.application;

import java.time.*;
import java.util.UUID;

public record Application(
    UUID id,
    UUID userId,
    UUID companyId,
    UUID jobOfferId,
    UUID contactId,
    String title,
    ApplicationStatus status,
    Channel applicationChannel,
    Priority priority,
    LocalDate appliedAt,
    String notes,
    Instant createdAt,
    Instant updatedAt,
    Instant archivedAt,
    String companyName,
    String jobOfferTitle,
    String contactName
) {
    public java.util.List<ApplicationStatus> getAllowedStatuses() {
        return status.next();
    }
}
