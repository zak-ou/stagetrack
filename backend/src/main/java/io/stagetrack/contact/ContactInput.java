package io.stagetrack.contact;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.UUID;

record ContactInput(
    @NotBlank @Size(max=80) String firstName,
    @NotBlank @Size(max=80) String lastName,
    @Size(max=120) String position,
    @Email @Size(max=254) String email,
    @Size(max=40) String phone,
    @Size(max=2048) String linkedInUrl,
    @Size(max=10000) String notes
) {}
