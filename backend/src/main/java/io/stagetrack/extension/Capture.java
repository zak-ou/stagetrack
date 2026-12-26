package io.stagetrack.extension;

import io.stagetrack.joboffer.*;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.UUID;

record Capture(@NotNull UUID requestId, @NotBlank @Size(max=180) String company,
    @NotBlank @Size(max=180) String title,@NotBlank @Size(max=2048) String sourceUrl,
    @NotNull Source source,@Size(max=180) String location,@Size(max=10000) String description,
    @Size(max=2000) String requiredSkills, EmploymentType employmentType,WorkMode workMode,
    LocalDate publishedAt,LocalDate deadline,boolean createApplication,UUID updateId,boolean distinct) {

    @AssertTrue(message="Dates invalides")
    public boolean isValidPeriod() { return publishedAt==null || deadline==null || !deadline.isBefore(publishedAt); }
}
