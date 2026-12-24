package io.stagetrack.company;

import io.stagetrack.common.domain.*;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CompanyRepository extends OwnedRepository<Company> {
    public CompanyRepository(JdbcClient db) {
        super(db, Company.class, "companies", false);
    }

    Page<Company> list(UUID owner, Map<String,String> query) {
        return search(owner, query, "r.name,r.location,r.industry,r.description",
            Map.of("createdAt", "r.created_at",
                "updatedAt", "r.updated_at",
                "name", "r.name",
                "location", "r.location",
                "industry", "r.industry"),
            Map.of(), true);
    }

    Company create(UUID owner, CompanyInput input) {
        UUID id = UUID.randomUUID();
        db.sql("""
            INSERT INTO stagetrack.companies
                (id, user_id, name, industry, website, location, description, logo_url)
            VALUES (?,?,?,?,?,?,?,?)
            """).params(id, owner,
                input.name(),
                input.industry(),
                input.website(),
                input.location(),
                input.description(),
                input.logoUrl()).update();
        return get(owner, id);
    }

    Company update(UUID owner, UUID id, CompanyInput input) {
        db.sql("""
            UPDATE stagetrack.companies SET name=?, industry=?, website=?, location=?, description=?, logo_url=?,
                updated_at=CURRENT_TIMESTAMP WHERE user_id=? AND id=?
            """).params(input.name(),
                input.industry(),
                input.website(),
                input.location(),
                input.description(),
                input.logoUrl(),
                owner, id).update();
        return get(owner, id);
    }

    void setArchived(UUID owner, UUID id, boolean archived) {
        archive(owner, id, archived);
    }
}
