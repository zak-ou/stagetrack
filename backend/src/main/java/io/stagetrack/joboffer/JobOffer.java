package io.stagetrack.joboffer;

import java.time.*;
import java.util.UUID;

public record JobOffer(
    UUID id,
    UUID userId,
    UUID companyId,
    String title,
    String description,
    Source source,
    String sourceUrl,
    EmploymentType employmentType,
    WorkMode workMode,
    String location,
    String requiredSkills,
    LocalDate publishedAt,
    LocalDate deadline,
    Instant createdAt,
    Instant updatedAt,
    Instant archivedAt,
    String companyName,
    boolean fromExtension
) {}
