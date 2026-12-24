package io.stagetrack.company;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.UUID;

record CompanyInput(
    @NotBlank @Size(max=180) String name,
    @Size(max=120) String industry,
    @Size(max=2048) String website,
    @Size(max=180) String location,
    @Size(max=10000) String description,
    @Size(max=2048) String logoUrl
) {}
