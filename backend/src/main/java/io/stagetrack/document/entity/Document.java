package io.stagetrack.document.entity;

import java.time.Instant;
import java.util.UUID;

public record Document(UUID id, UUID userId, String name, String description, Type type,
                       Instant createdAt, Instant updatedAt, Instant archivedAt,
                       int versionNumber, long sizeBytes, long applicationCount) {
    public enum Type { CV, COVER_LETTER, CERTIFICATE, DIPLOMA, PORTFOLIO, OTHER }
}
