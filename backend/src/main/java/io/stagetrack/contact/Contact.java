package io.stagetrack.contact;

import java.time.*;
import java.util.UUID;

public record Contact(
    UUID id,
    UUID userId,
    UUID companyId,
    String firstName,
    String lastName,
    String position,
    String email,
    String phone,
    String linkedInUrl,
    String notes,
    Instant createdAt,
    Instant updatedAt
) {}
