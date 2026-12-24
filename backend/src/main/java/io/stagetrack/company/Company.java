package io.stagetrack.company;

import java.time.*;
import java.util.UUID;

public record Company(
    UUID id,
    UUID userId,
    String name,
    String industry,
    String website,
    String location,
    String description,
    String logoUrl,
    Instant createdAt,
    Instant updatedAt,
    Instant archivedAt
) {}
