package io.stagetrack.reminder;

import com.fasterxml.jackson.databind.node.ObjectNode;
import io.stagetrack.calendar.*;
import io.stagetrack.common.domain.*;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReminderService {
    private final JdbcClient db;
    private final EventRepository events;
    private final Inputs inputs;
    private static final String OPEN = "status IN ('PENDING','PROCESSING','FAILED')";
    private static final String RESET = "next_attempt_at=NULL,lease_id=NULL,lease_until=NULL,updated_at=CURRENT_TIMESTAMP";

    ReminderService(JdbcClient db, EventRepository events, Inputs inputs) {
        this.db = db;
        this.events = events;
        this.inputs = inputs;
    }

    Page<Reminder> list(UUID owner, UUID eventId, Map<String,String> params) {
        var q = new AgendaQuery(db,owner,params,
            "stagetrack.reminders r JOIN stagetrack.calendar_events e ON r.event_id=e.id AND r.user_id=e.user_id")
            .where("e.deleted_at IS NULL").period("r.remind_at","r.remind_at")
            .filter("type","e.type",CalendarEvent.Type.class).filter("channel","r.channel",Reminder.Channel.class)
            .filter("status","r.status",Reminder.Status.class);
        if (eventId != null) {
            events.get(owner,eventId,false);
            q.bind("r.event_id=:eventId","eventId",eventId);
        }
        return q.page(Reminder.class,"r.*","r.remind_at");
    }

    private Reminder get(UUID owner, UUID id) {
        return db.sql("SELECT * FROM stagetrack.reminders WHERE user_id=? AND id=?")
            .params(owner,id).query(Reminder.class).optional().orElseThrow(Inputs::missing);
    }

    private void check(CalendarEvent event, ReminderInput input, UUID id) {
        if (event.status()!=CalendarEvent.Status.SCHEDULED) throw Inputs.bad("Événement clos.");
        if (input.channel()==Reminder.Channel.EMAIL && !db.sql(
            "SELECT email_reminders FROM stagetrack.users WHERE id=? FOR UPDATE")
            .param(event.userId()).query(Boolean.class).single()) throw Inputs.bad("Activez les e-mails dans les préférences.");
        if (db.sql("""
            SELECT count(*) FROM stagetrack.reminders WHERE event_id=? AND id<>? AND channel=? AND remind_at=?
            AND status<>'CANCELLED'
            """).params(event.id(),id,input.channel().name(),input.remindAt().atOffset(ZoneOffset.UTC))
                .query(Long.class).single()>0) throw Inputs.bad("Ce rappel existe déjà.");
    }

    @Transactional
    public Reminder create(UUID owner, UUID eventId, ObjectNode body) {
        var event = events.get(owner,eventId,true);
        var input = inputs.read(ReminderInput.class,null,body);
        var id = UUID.randomUUID();
        check(event,input,id);
        db.sql("INSERT INTO stagetrack.reminders(id,user_id,event_id,remind_at,channel) VALUES (?,?,?,?,?)")
            .params(id,owner,eventId,input.remindAt().atOffset(ZoneOffset.UTC),input.channel().name()).update();
        return get(owner,id);
    }

    @Transactional
    public Reminder update(UUID owner, UUID id, ObjectNode body) {
        var previous = get(owner,id);
        var event = events.get(owner,previous.eventId(),true);
        var input = inputs.read(ReminderInput.class,get(owner,id),body);
        check(event,input,id);
        if (db.sql("UPDATE stagetrack.reminders SET "+RESET+
            ",remind_at=?,channel=?,status='PENDING',retry_count=0 WHERE user_id=? AND id=? AND "+OPEN)
            .params(input.remindAt().atOffset(ZoneOffset.UTC),input.channel().name(),owner,id).update()!=1)
            throw Inputs.bad("Rappel déjà traité.");
        return get(owner,id);
    }

    @Transactional
    public void cancel(UUID owner, UUID id) {
        var current = get(owner,id);
        events.get(owner,current.eventId(),true);
        db.sql("UPDATE stagetrack.reminders SET "+RESET+",status='CANCELLED' WHERE user_id=? AND id=? AND "+OPEN)
            .params(owner,id).update();
    }

    public void cancelForEvent(UUID owner, UUID event) {
        db.sql("UPDATE stagetrack.reminders SET "+RESET+",status='CANCELLED' WHERE user_id=? AND event_id=? AND "+OPEN)
            .params(owner,event).update();
    }

    public void shift(UUID owner, UUID event, Duration delta) {
        if (delta.isZero()) return;
        var rows = db.sql("SELECT * FROM stagetrack.reminders WHERE user_id=? AND event_id=? AND "+OPEN+" FOR UPDATE")
            .params(owner,event).query(Reminder.class).list();
        for (var r:rows) {
            db.sql("UPDATE stagetrack.reminders SET "+RESET+",status='PENDING',retry_count=0,remind_at=? WHERE id=? AND user_id=? AND "+OPEN)
                .params(r.remindAt().plus(delta).atOffset(ZoneOffset.UTC),r.id(),owner).update();
        }
    }
}
