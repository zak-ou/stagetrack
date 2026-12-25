package io.stagetrack.notification;

import io.stagetrack.calendar.CalendarEvent;
import io.stagetrack.reminder.Reminder;
import java.time.*;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class InAppSender implements NotificationSender {
    private final JdbcClient db;

    InAppSender(JdbcClient db) { this.db = db; }

    public Reminder.Channel channel() { return Reminder.Channel.IN_APP; }

    public void send(Reminder reminder, CalendarEvent event, String accountEmail, Instant now) {
        Notification.Type type = switch (event.type()) {
            case INTERVIEW -> Notification.Type.INTERVIEW_REMINDER;
            case FOLLOW_UP -> Notification.Type.FOLLOW_UP_REMINDER;
            case APPLICATION_DEADLINE -> Notification.Type.DEADLINE_REMINDER;
            case PERSONAL -> Notification.Type.SYSTEM;
        };
        db.sql("""
            INSERT INTO stagetrack.notifications
                (id,user_id,reminder_id,type,title,message,related_resource_id,related_resource_type,created_at)
            VALUES (?,?,?,?,?,?,?,'EVENT',?)
            """).params(UUID.randomUUID(),event.userId(),reminder.id(),type.name(),event.title(),
                "Un rappel est arrivé à échéance. Consultez votre calendrier.",event.id(),now.atOffset(ZoneOffset.UTC)).update();
    }
}
