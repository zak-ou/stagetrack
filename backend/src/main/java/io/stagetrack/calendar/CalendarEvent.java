package io.stagetrack.calendar;

import java.time.Instant;
import java.util.UUID;

public record CalendarEvent(UUID id, UUID userId, UUID applicationId, UUID jobOfferId, String title,
    String description, Type type, Instant startAt, Instant endAt, boolean allDay, String location,
    String meetingUrl, InterviewType interviewType, Mode mode, Status status, Instant createdAt, Instant updatedAt) {
    public enum Type { INTERVIEW, FOLLOW_UP, APPLICATION_DEADLINE, PERSONAL }
    public enum InterviewType { TECHNICAL, HR, OTHER }
    public enum Mode { ONSITE, PHONE, VIDEO }
    public enum Status { SCHEDULED, COMPLETED, CANCELLED }
}
