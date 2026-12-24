package io.stagetrack.joboffer;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.UUID;

record JobOfferInput(
    @NotNull UUID companyId,
    @NotBlank @Size(max=180) String title,
    @Size(max=10000) String description,
    Source source,
    @Size(max=2048) String sourceUrl,
    EmploymentType employmentType,
    WorkMode workMode,
    @Size(max=180) String location,
    @Size(max=2000) String requiredSkills,
    LocalDate publishedAt,
    LocalDate deadline
) {
    JobOfferInput {
        if (source == null) source = Source.OTHER;
        if (employmentType == null) employmentType = EmploymentType.OTHER;
        if (workMode == null) workMode = WorkMode.UNSPECIFIED;
    }
}
