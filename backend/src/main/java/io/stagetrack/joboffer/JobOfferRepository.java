package io.stagetrack.joboffer;

import io.stagetrack.common.domain.*;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JobOfferRepository extends OwnedRepository<JobOffer> {
    public JobOfferRepository(JdbcClient db) {
        super(db, JobOffer.class, "job_offers", true);
    }

    Page<JobOffer> list(UUID owner, Map<String,String> query) {
        return search(owner, query, "r.title,r.description,r.location,r.required_skills,c.name",
            Map.of("createdAt", "r.created_at",
                "updatedAt", "r.updated_at",
                "title", "r.title",
                "deadline", "r.deadline",
                "publishedAt", "r.published_at",
                "location", "r.location",
                "companyName", "c.name"),
            Map.of("employmentType", "r.employment_type",
                "workMode", "r.work_mode",
                "companyId", "r.company_id"), true);
    }

    JobOffer create(UUID owner, JobOfferInput input) {
        UUID id = UUID.randomUUID();
        db.sql("""
            INSERT INTO stagetrack.job_offers
                (id, user_id, company_id, title, description, source, source_url, employment_type, work_mode, location, required_skills, published_at, deadline)
            VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)
            """).params(id, owner,
                input.companyId(),
                input.title(),
                input.description(),
                code(input.source()),
                input.sourceUrl(),
                code(input.employmentType()),
                code(input.workMode()),
                input.location(),
                input.requiredSkills(),
                input.publishedAt(),
                input.deadline()).update();
        return get(owner, id);
    }

    JobOffer update(UUID owner, UUID id, JobOfferInput input) {
        db.sql("""
            UPDATE stagetrack.job_offers SET company_id=?, title=?, description=?, source=?, source_url=?, employment_type=?, work_mode=?, location=?, required_skills=?, published_at=?, deadline=?,
                updated_at=CURRENT_TIMESTAMP WHERE user_id=? AND id=?
            """).params(input.companyId(),
                input.title(),
                input.description(),
                code(input.source()),
                input.sourceUrl(),
                code(input.employmentType()),
                code(input.workMode()),
                input.location(),
                input.requiredSkills(),
                input.publishedAt(),
                input.deadline(),
                owner, id).update();
        return get(owner, id);
    }

    void setArchived(UUID owner, UUID id, boolean archived) {
        archive(owner, id, archived);
    }
}
