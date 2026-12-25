package io.stagetrack.notification;

import io.stagetrack.calendar.CalendarEvent;
import io.stagetrack.reminder.Reminder;
import java.time.Instant;

public interface NotificationSender {
    Reminder.Channel channel();
    void send(Reminder reminder, CalendarEvent event, String accountEmail, Instant now);
}
