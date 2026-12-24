package io.stagetrack.application;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.UUID;

record ApplicationInput(
    @NotNull UUID companyId,
    UUID jobOfferId,
    UUID contactId,
    @NotBlank @Size(max=180) String title,
    ApplicationStatus status,
    Channel applicationChannel,
    Priority priority,
    @PastOrPresent LocalDate appliedAt,
    @Size(max=10000) String notes
) {
    ApplicationInput {
        if (status == null) status = ApplicationStatus.DRAFT;
        if (applicationChannel == null) applicationChannel = Channel.OTHER;
        if (priority == null) priority = Priority.MEDIUM;
        if (appliedAt == null && status == ApplicationStatus.APPLIED) appliedAt = LocalDate.now();
    }
}
