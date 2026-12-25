package io.stagetrack.calendar;

import java.time.Instant;
import java.util.UUID;
import jakarta.validation.constraints.*;
import io.stagetrack.calendar.CalendarEvent.*;
import io.stagetrack.common.domain.Inputs;

record EventInput(UUID applicationId, UUID jobOfferId, @NotBlank @Size(max=180) String title,
    @Size(max=5000) String description, @NotNull Type type, @NotNull Instant startAt, @NotNull Instant endAt,
    boolean allDay, @Size(max=300) String location, @Size(max=2048) String meetingUrl,
    InterviewType interviewType, Mode mode) {

    void check() {
        if (!endAt.isAfter(startAt)) throw Inputs.bad("La fin doit suivre le début.");
        Inputs.url(meetingUrl);
        if (type != Type.INTERVIEW && (mode != null || interviewType != null))
            throw Inputs.bad("Ces champs sont réservés aux entretiens.");
    }
}
