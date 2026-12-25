package io.stagetrack.reminder;

import java.time.Instant;
import jakarta.validation.constraints.NotNull;

public record ReminderInput(@NotNull Instant remindAt, @NotNull Reminder.Channel channel) {}
