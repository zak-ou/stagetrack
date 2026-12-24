package io.stagetrack.contact;

import io.stagetrack.common.domain.*;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ContactRepository extends OwnedRepository<Contact> {
    public ContactRepository(JdbcClient db) {
        super(db, Contact.class, "contacts", false);
    }

    Page<Contact> list(UUID owner, Map<String,String> query) {
        return search(owner, query, "r.first_name,r.last_name,r.email,r.position,r.notes",
            Map.of("createdAt", "r.created_at",
                "updatedAt", "r.updated_at",
                "lastName", "r.last_name",
                "firstName", "r.first_name"),
            Map.of("companyId", "r.company_id"), false);
    }

    Contact create(UUID owner, UUID companyId, ContactInput input) {
        UUID id = UUID.randomUUID();
        db.sql("""
            INSERT INTO stagetrack.contacts
                (id, user_id, company_id, first_name, last_name, position, email, phone, linked_in_url, notes)
            VALUES (?,?,?,?,?,?,?,?,?,?)
            """).params(id, owner, companyId,
                input.firstName(),
                input.lastName(),
                input.position(),
                input.email(),
                input.phone(),
                input.linkedInUrl(),
                input.notes()).update();
        return get(owner, id);
    }

    Contact update(UUID owner, UUID id, ContactInput input) {
        db.sql("""
            UPDATE stagetrack.contacts SET first_name=?, last_name=?, position=?, email=?, phone=?, linked_in_url=?, notes=?,
                updated_at=CURRENT_TIMESTAMP WHERE user_id=? AND id=?
            """).params(input.firstName(),
                input.lastName(),
                input.position(),
                input.email(),
                input.phone(),
                input.linkedInUrl(),
                input.notes(),
                owner, id).update();
        return get(owner, id);
    }

    void delete(UUID owner, UUID id) {
        if (db.sql("DELETE FROM stagetrack.contacts WHERE user_id=? AND id=?")
            .params(owner, id).update() == 0) throw Inputs.missing();
    }
}
