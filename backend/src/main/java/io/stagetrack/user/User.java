package io.stagetrack.user;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.Instant;
import java.util.UUID;

public record User(UUID id, String firstName, String lastName, String email,
                   @JsonIgnore String passwordHash, Role role, boolean isActive,
                   Instant createdAt, Instant updatedAt) {
    public enum Role { USER, ADMIN }

    public record Profile(UUID id, String firstName, String lastName, String email, Role role) {}

    public Profile profile() {
        return new Profile(id, firstName, lastName, email, role);
    }
}
