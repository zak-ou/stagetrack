package io.stagetrack.document.repository;

import io.stagetrack.common.domain.Inputs;
import io.stagetrack.document.entity.ApplicationDocument;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AttachmentRepository {
    private static final String SELECT="""
        SELECT a.*,p.title,v.document_id,d.name,v.version_number,v.original_file_name
        FROM stagetrack.application_documents a
        JOIN stagetrack.applications p ON p.id=a.application_id
        JOIN stagetrack.document_versions v ON v.id=a.document_version_id
        JOIN stagetrack.documents d ON d.id=v.document_id
        WHERE a.user_id=?
        """;
    private final JdbcClient db;

    public AttachmentRepository(JdbcClient db) { this.db=db; }

    public List<ApplicationDocument> list(UUID user,UUID id,boolean byDocument,boolean history) {
        String filter=byDocument?" AND d.id=?":" AND p.id=?";
        if (!history) filter+=" AND a.detached_at IS NULL";
        return db.sql(SELECT+filter+" ORDER BY a.attached_at DESC").params(user,id).query(ApplicationDocument.class).list();
    }

    public ApplicationDocument attach(UUID user,UUID app,UUID version) {
        UUID id=UUID.randomUUID();
        int count=db.sql("""
            INSERT INTO stagetrack.application_documents (id,user_id,application_id,document_version_id)
            SELECT ?,?,?,? WHERE NOT EXISTS (SELECT 1 FROM stagetrack.application_documents
               WHERE application_id=? AND document_version_id=? AND detached_at IS NULL)
            """).params(id,user,app,version,app,version).update();
        if (count==0) throw Inputs.bad("Cette version est déjà associée.");
        return db.sql(SELECT+" AND a.id=?").params(user,id).query(ApplicationDocument.class).single();
    }

    public void detach(UUID user,UUID app,UUID id) {
        if (db.sql("""
            UPDATE stagetrack.application_documents SET detached_at=CURRENT_TIMESTAMP
            WHERE user_id=? AND application_id=? AND id=? AND detached_at IS NULL
            """).params(user,app,id).update()==0) throw Inputs.missing();
    }
}
