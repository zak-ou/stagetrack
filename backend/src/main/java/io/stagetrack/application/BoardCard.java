package io.stagetrack.application;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

record BoardCard(UUID id, UUID companyId, String companyName, String logoUrl, String title,
                 String employmentType, LocalDate appliedAt, Priority priority, ApplicationStatus status) {
    public List<ApplicationStatus> getAllowedStatuses() {
        return status.next();
    }
}
