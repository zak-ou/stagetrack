package io.stagetrack.application;

import java.time.Instant;
import java.util.UUID;

public record ApplicationStatusHistory(UUID id, UUID applicationId, ApplicationStatus previousStatus,
    ApplicationStatus newStatus, Instant changedAt, String notes, boolean correction) {}
