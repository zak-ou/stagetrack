package io.stagetrack.document.entity;

import java.time.Instant;
import java.util.UUID;

public record ApplicationDocument(UUID id, UUID applicationId, UUID documentVersionId, Instant attachedAt,
    Instant detachedAt, String title, UUID documentId, String name, int versionNumber, String originalFileName) {}
