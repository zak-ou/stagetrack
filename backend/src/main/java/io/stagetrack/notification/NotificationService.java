package io.stagetrack.notification;

import io.stagetrack.common.domain.*;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class NotificationService {
    private final JdbcClient db;
    private final Clock clock;

    NotificationService(JdbcClient db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    Page<Notification> list(UUID owner, Map<String,String> params) {
        var q = new AgendaQuery(db,owner,params,"stagetrack.notifications r")
            .period("r.created_at","r.created_at").filter("type","r.type",Notification.Type.class);
        switch (params.getOrDefault("status","")) {
            case "READ" -> q.where("r.read_at IS NOT NULL");
            case "UNREAD" -> q.where("r.read_at IS NULL");
            case "" -> {}
            default -> throw Inputs.bad("Statut invalide.");
        }
        return q.page(Notification.class,"r.*","r.created_at DESC");
    }

    long count(UUID owner) {
        return db.sql("SELECT count(*) FROM stagetrack.notifications WHERE user_id=? AND read_at IS NULL")
            .param(owner).query(Long.class).single();
    }

    void read(UUID owner, UUID id) {
        var now = clock.instant().atOffset(ZoneOffset.UTC);
        if (id==null) {
            db.sql("UPDATE stagetrack.notifications SET read_at=? WHERE user_id=? AND read_at IS NULL")
                .params(now,owner).update();
        } else if (db.sql("UPDATE stagetrack.notifications SET read_at=coalesce(read_at,?) WHERE user_id=? AND id=?")
            .params(now,owner,id).update()==0) throw Inputs.missing();
    }

    void delete(UUID owner, UUID id) {
        if (db.sql("DELETE FROM stagetrack.notifications WHERE user_id=? AND id=?")
            .params(owner,id).update()==0) throw Inputs.missing();
    }

    boolean enabled(UUID owner) {
        return db.sql("SELECT email_reminders FROM stagetrack.users WHERE id=?")
            .param(owner).query(Boolean.class).single();
    }

    @Transactional
    public void preferences(UUID owner, boolean email) {
        db.sql("UPDATE stagetrack.users SET email_reminders=?,updated_at=CURRENT_TIMESTAMP WHERE id=?")
            .params(email,owner).update();
        if (!email) db.sql("""
            UPDATE stagetrack.reminders SET status='CANCELLED',lease_id=NULL,lease_until=NULL,
                next_attempt_at=NULL,updated_at=CURRENT_TIMESTAMP
            WHERE user_id=? AND channel='EMAIL' AND status IN ('PENDING','FAILED','PROCESSING')
            """).param(owner).update();
    }
}
