package io.stagetrack.document.entity;

import java.time.Instant;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonIgnore;

public record DocumentVersion(UUID id, UUID documentId, int versionNumber, String originalFileName,
    @JsonIgnore UUID storageKey, String mimeType, long sizeBytes, String checksum, String notes, Instant createdAt) {}
