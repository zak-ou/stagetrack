package io.stagetrack.document.dto;

import io.stagetrack.document.entity.Document.Type;
import jakarta.validation.constraints.*;

public record Metadata(@NotBlank @Size(max=160) String name, @NotNull Type type, @Size(max=2000) String description) {}
