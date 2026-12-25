package io.stagetrack.application;

import io.stagetrack.common.domain.*;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ApplicationRepository extends OwnedRepository<Application> {
    public ApplicationRepository(JdbcClient db) {
        super(db, Application.class, "applications", true,
            ", o.title AS job_offer_title, concat_ws(' ', p.first_name, p.last_name) AS contact_name",
            " LEFT JOIN stagetrack.job_offers o ON o.id=r.job_offer_id AND o.user_id=r.user_id" +
            " LEFT JOIN stagetrack.contacts p ON p.id=r.contact_id AND p.user_id=r.user_id");
    }

    Page<BoardCard> board(UUID owner, Map<String,String> query) {
        return project(owner, query, BoardCard.class, """
            r.id, r.company_id, c.name AS company_name, c.logo_url, r.title,
            o.employment_type, r.applied_at, r.priority, r.status
            """, "r.title", Map.of("createdAt","r.created_at"),
            Map.of("companyId","r.company_id","priority","r.priority","employmentType","o.employment_type"));
    }

    Page<Application> list(UUID owner, Map<String,String> query) {
        return search(owner, query, "r.title,r.notes,c.name",
            Map.of("createdAt", "r.created_at",
                "updatedAt", "r.updated_at",
                "title", "r.title",
                "status", "r.status",
                "priority", "CASE r.priority WHEN 'HIGH' THEN 3 WHEN 'MEDIUM' THEN 2 ELSE 1 END",
                "appliedAt", "r.applied_at",
                "companyName", "c.name"),
            Map.of("companyId", "r.company_id",
                "status", "r.status",
                "priority", "r.priority",
                "jobOfferId", "r.job_offer_id",
                "employmentType", "o.employment_type"), true);
    }

    Application create(UUID owner, ApplicationInput input) {
        UUID id = UUID.randomUUID();
        db.sql("""
            INSERT INTO stagetrack.applications
                (id, user_id, company_id, job_offer_id, contact_id, title, status, application_channel, priority, applied_at, notes)
            VALUES (?,?,?,?,?,?,?,?,?,?,?)
            """).params(id, owner,
                input.companyId(),
                input.jobOfferId(),
                input.contactId(),
                input.title(),
                code(input.status()),
                code(input.applicationChannel()),
                code(input.priority()),
                input.appliedAt(),
                input.notes()).update();
        return get(owner, id);
    }

    Application update(UUID owner, UUID id, ApplicationInput input) {
        db.sql("""
            UPDATE stagetrack.applications SET company_id=?, job_offer_id=?, contact_id=?, title=?, status=?, application_channel=?, priority=?, applied_at=?, notes=?,
                updated_at=CURRENT_TIMESTAMP WHERE user_id=? AND id=?
            """).params(input.companyId(),
                input.jobOfferId(),
                input.contactId(),
                input.title(),
                code(input.status()),
                code(input.applicationChannel()),
                code(input.priority()),
                input.appliedAt(),
                input.notes(),
                owner, id).update();
        return get(owner, id);
    }

    void setArchived(UUID owner, UUID id, boolean archived) {
        archive(owner, id, archived);
    }
}
