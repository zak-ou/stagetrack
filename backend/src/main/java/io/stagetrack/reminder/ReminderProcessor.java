package io.stagetrack.reminder;

import io.stagetrack.calendar.*;
import io.stagetrack.notification.NotificationSender;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class ReminderProcessor {
    private static final String DUE = """
        remind_at<=:now AND (status='PENDING'
          OR (status='FAILED' AND retry_count<3 AND next_attempt_at<=:now)
          OR (status='PROCESSING' AND lease_until<=:now))
        """;
    private final JdbcClient db;
    private final Clock clock;
    private final TransactionTemplate tx;
    private final EventRepository events;
    private final Map<Reminder.Channel,NotificationSender> senders = new EnumMap<>(Reminder.Channel.class);

    public ReminderProcessor(JdbcClient db, Clock clock, TransactionTemplate tx,
                             EventRepository events, List<NotificationSender> channels) {
        this.db = db;
        this.clock = clock;
        this.tx = tx;
        this.events = events;
        channels.forEach(channel -> senders.put(channel.channel(),channel));
    }

    private OffsetDateTime now() { return clock.instant().atOffset(ZoneOffset.UTC); }

    public void processDue() {
        var batch = db.sql("SELECT * FROM stagetrack.reminders WHERE "+DUE+" ORDER BY remind_at,id LIMIT 32")
            .param("now",now()).query(Reminder.class).list();
        for (var candidate : batch) {
            UUID lease = UUID.randomUUID();
            // Recheck the predicate under an update lock, then commit the reservation independently.
            boolean claimed = Boolean.TRUE.equals(tx.execute(s -> db.sql("""
                UPDATE stagetrack.reminders SET status='PROCESSING',lease_id=:lease,lease_until=:until,
                    updated_at=:now WHERE id=:id AND
                """+DUE).param("lease",lease).param("until",now().plusMinutes(2))
                    .param("now",now()).param("id",candidate.id()).update()==1));
            if (!claimed) continue;
            try {
                tx.executeWithoutResult(s -> deliver(candidate,lease));
            } catch (RuntimeException failure) {
                // Never log SMTP exception text, event data or the destination.
                tx.executeWithoutResult(s -> db.sql("""
                    UPDATE stagetrack.reminders SET status='FAILED',retry_count=retry_count+1,
                        next_attempt_at=CASE WHEN retry_count>=2 THEN NULL ELSE CAST(? AS timestamp with time zone) END,
                        lease_id=NULL,lease_until=NULL,updated_at=?
                    WHERE id=? AND status='PROCESSING' AND lease_id=?
                    """).params(now().plusMinutes(1L << candidate.retryCount()),now(),candidate.id(),lease).update());
            }
        }
    }

    private record Recipient(String email, boolean emailReminders, boolean isActive) {}

    private void deliver(Reminder candidate, UUID lease) {
        var event = events.get(candidate.userId(),candidate.eventId(),true);
        var recipient = db.sql("SELECT email,email_reminders,is_active FROM stagetrack.users WHERE id=? FOR UPDATE")
            .param(candidate.userId()).query(Recipient.class).single();
        var reserved = db.sql("""
            SELECT * FROM stagetrack.reminders WHERE id=? AND lease_id=? AND status='PROCESSING' FOR UPDATE
            """).params(candidate.id(),lease).query(Reminder.class).optional();
        if (reserved.isEmpty()) return;
        var reminder = reserved.get();
        boolean allowed = event.status()==CalendarEvent.Status.SCHEDULED && recipient.isActive()
            && (reminder.channel()!=Reminder.Channel.EMAIL || recipient.emailReminders());
        if (allowed) senders.get(reminder.channel()).send(reminder,event,recipient.email(),clock.instant());
        db.sql("""
            UPDATE stagetrack.reminders SET status=?,sent_at=?,lease_id=NULL,lease_until=NULL,
                next_attempt_at=NULL,updated_at=? WHERE id=? AND lease_id=?
            """).params(allowed ? "SENT" : "CANCELLED",allowed ? now() : null,now(),reminder.id(),lease).update();
    }
}
