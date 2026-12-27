package io.stagetrack.calendar;

import io.stagetrack.common.domain.*;
import java.util.*;
import java.time.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class EventRepository {
    private final JdbcClient db;
    private final Clock clock;

    EventRepository(JdbcClient db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    public CalendarEvent get(UUID owner, UUID id, boolean lock) {
        return db.sql("SELECT * FROM stagetrack.calendar_events WHERE user_id=? AND id=? AND deleted_at IS NULL"
                + (lock ? " FOR UPDATE" : ""))
            .params(owner,id).query(CalendarEvent.class).optional().orElseThrow(Inputs::missing);
    }

    public Page<CalendarEvent> list(UUID owner, Map<String,String> params) {
        var query = new AgendaQuery(db,owner,params,"stagetrack.calendar_events r")
            .where("r.deleted_at IS NULL").period("r.start_at","r.end_at")
            .filter("type","r.type",CalendarEvent.Type.class).filter("status","r.status",CalendarEvent.Status.class);
        if (params.containsKey("applicationId")) {
            try {
                query.bind("r.application_id=:app","app",UUID.fromString(params.get("applicationId")));
            } catch (IllegalArgumentException e) { throw Inputs.bad("Candidature invalide."); }
        }
        String order = "r.start_at";
        if (params.containsKey("timing")) {
            var now = clock.instant().atOffset(ZoneOffset.UTC);
            query.where("r.status='SCHEDULED'");
            switch (params.get("timing")) {
                case "overdue" -> {
                    query.bind("r.start_at<:now","now",now);
                    order += " DESC";
                }
                case "upcoming" -> query.bind("r.start_at>=:now","now",now);
                default -> throw Inputs.bad("Filtre temporel invalide.");
            }
        }
        return query.page(CalendarEvent.class,"r.*",order);
    }

    record Deadline(UUID id, String title, String companyName, LocalDate deadline) {}

    Page<Deadline> deadlines(UUID owner, Map<String,String> params) {
        var q = new AgendaQuery(db,owner,params,
            "stagetrack.job_offers r JOIN stagetrack.companies c ON c.id=r.company_id AND c.user_id=r.user_id")
            .where("r.archived_at IS NULL AND r.deadline IS NOT NULL");
        try {
            if (params.containsKey("from")) q.bind("r.deadline>=:d1","d1",LocalDate.parse(params.get("from")));
            if (params.containsKey("to")) q.bind("r.deadline<:d2","d2",LocalDate.parse(params.get("to")));
        } catch (DateTimeException e) { throw Inputs.bad("Date invalide."); }
        return q.page(Deadline.class,"r.id,r.title,c.name AS company_name,r.deadline","r.deadline");
    }

    CalendarEvent save(UUID owner, UUID id, EventInput input, boolean create) {
        String sql = create ? """
            INSERT INTO stagetrack.calendar_events
            (application_id,job_offer_id,title,description,type,start_at,end_at,all_day,location,meeting_url,
             interview_type,mode,user_id,id) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """ : """
            UPDATE stagetrack.calendar_events SET application_id=?,job_offer_id=?,title=?,description=?,
            type=?,start_at=?,end_at=?,all_day=?,location=?,meeting_url=?,interview_type=?,mode=?,
            updated_at=CURRENT_TIMESTAMP WHERE user_id=? AND id=?
            """;
        db.sql(sql).params(input.applicationId(), input.jobOfferId(), input.title().strip(),input.description(),
            input.type().name(), input.startAt().atOffset(ZoneOffset.UTC), input.endAt().atOffset(ZoneOffset.UTC),
            input.allDay(),input.location(),input.meetingUrl(),Objects.toString(input.interviewType(),null),
            Objects.toString(input.mode(),null),owner,id).update();
        return get(owner,id,false);
    }

    void status(UUID owner, UUID id, CalendarEvent.Status status, boolean delete) {
        db.sql("UPDATE stagetrack.calendar_events SET status=?,updated_at=CURRENT_TIMESTAMP"
            +(delete ? ",deleted_at=CURRENT_TIMESTAMP" : "")+" WHERE user_id=? AND id=?")
            .params(status.name(),owner,id).update();
    }
}
