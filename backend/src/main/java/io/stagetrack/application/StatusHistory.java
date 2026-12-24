package io.stagetrack.application;

import io.stagetrack.common.domain.Inputs;
import jakarta.validation.constraints.*;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class StatusHistory {
    record Change(@NotNull ApplicationStatus status, @Size(max=2000) String notes, boolean correction) {}

    private final ApplicationRepository applications;
    private final JdbcClient db;

    StatusHistory(ApplicationRepository applications, JdbcClient db) {
        this.applications = applications;
        this.db = db;
    }

    void record(Application application, ApplicationStatus previous, String notes, boolean correction) {
        db.sql("""
            INSERT INTO stagetrack.application_status_history
                (id,application_id,previous_status,new_status,changed_at,notes,correction)
            VALUES (?,?,?,?,?,?,?)
            """).params(UUID.randomUUID(), application.id(), previous == null ? null : previous.name(),
                application.status().name(), Timestamp.from(Instant.now()), notes, correction).update();
    }

    @Transactional
    public Application change(UUID owner, UUID id, Change change) {
        var current = applications.lock(owner, id);
        var previous = current.status();
        if (previous == change.status()) throw Inputs.bad("Le statut est inchangé.");
        if (!change.correction() && !previous.next().contains(change.status()))
            throw Inputs.bad("Transition impossible. Pour rectifier une erreur, utilisez une correction.");
        if (change.correction() && (change.notes() == null || change.notes().isBlank()))
            throw Inputs.bad("Précisez le motif de la correction.");
        db.sql("""
            UPDATE stagetrack.applications SET status=?, updated_at=CURRENT_TIMESTAMP,
                applied_at=CASE WHEN ?='APPLIED' THEN COALESCE(applied_at,CURRENT_DATE) ELSE applied_at END
            WHERE user_id=? AND id=?
            """).params(change.status().name(),change.status().name(),owner,id).update();
        var updated = applications.get(owner, id);
        record(updated, previous, change.notes(), change.correction());
        return updated;
    }

    List<ApplicationStatusHistory> history(UUID owner, UUID id) {
        applications.get(owner, id);
        return db.sql("""
            SELECT h.* FROM stagetrack.application_status_history h
            JOIN stagetrack.applications a ON a.id=h.application_id
            WHERE a.user_id=? AND h.application_id=? ORDER BY h.sequence_number
            """).params(owner,id).query(ApplicationStatusHistory.class).list();
    }
}
