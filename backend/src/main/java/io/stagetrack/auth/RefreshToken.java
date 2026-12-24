package io.stagetrack.auth;

import java.time.Instant;
import java.util.UUID;

record RefreshToken(UUID id, UUID userId, String tokenHash, Instant expiresAt,
                    Instant revokedAt, Instant createdAt) {}
