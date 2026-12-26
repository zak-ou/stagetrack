package io.stagetrack.document.repository;

import io.stagetrack.common.domain.*;
import io.stagetrack.document.dto.Metadata;
import io.stagetrack.document.entity.*;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class DocumentRepository extends OwnedRepository<Document> {
    public DocumentRepository(JdbcClient db) {
        super(db,Document.class,"documents",false,"""
            , v.version_number, v.size_bytes,
              (SELECT count(DISTINCT a.application_id) FROM stagetrack.application_documents a
               JOIN stagetrack.document_versions x ON x.id=a.document_version_id
               WHERE x.document_id=r.id AND a.detached_at IS NULL) AS application_count
            ""","""
             JOIN stagetrack.document_versions v ON v.document_id=r.id AND
             v.version_number=(SELECT max(y.version_number) FROM stagetrack.document_versions y WHERE y.document_id=r.id)
            """);
    }

    public Page<Document> list(UUID user, Map<String,String> params) {
        return search(user,params,"r.name,r.description",Map.of("createdAt","r.created_at","updatedAt","r.updated_at",
            "name","lower(r.name)","sizeBytes","v.size_bytes"),Map.of("type","r.type"),true);
    }

    public void create(UUID user, UUID id, Metadata m) {
        db.sql("INSERT INTO stagetrack.documents(id,user_id,name,type,description) VALUES(?,?,?,?,?)")
            .params(id,user,m.name().strip(),m.type().name(),m.description()).update();
    }

    public void edit(UUID user, UUID id, Metadata m) {
        db.sql("UPDATE stagetrack.documents SET name=?,type=?,description=?,updated_at=CURRENT_TIMESTAMP WHERE id=? AND user_id=?")
            .params(m.name().strip(),m.type().name(),m.description(),id,user).update();
    }

    public void archive(UUID user, UUID id, boolean value) { super.archive(user,id,value); }

    public List<DocumentVersion> versions(UUID user, UUID id) {
        get(user,id);
        return db.sql("SELECT * FROM stagetrack.document_versions WHERE user_id=? AND document_id=? ORDER BY version_number DESC")
            .params(user,id).query(DocumentVersion.class).list();
    }

    public DocumentVersion version(UUID user, UUID id) {
        return db.sql("SELECT * FROM stagetrack.document_versions WHERE user_id=? AND id=?")
            .params(user,id).query(DocumentVersion.class).optional().orElseThrow(Inputs::missing);
    }

    public void append(UUID user, DocumentVersion v) {
        db.sql("""
            INSERT INTO stagetrack.document_versions(id,user_id,document_id,version_number,original_file_name,
              storage_key,mime_type,size_bytes,checksum,notes) VALUES(?,?,?,?,?,?,?,?,?,?)
            """).params(v.id(),user,v.documentId(),v.versionNumber(),v.originalFileName(),v.storageKey(),
                v.mimeType(),v.sizeBytes(),v.checksum(),v.notes()).update();
        db.sql("UPDATE stagetrack.documents SET updated_at=CURRENT_TIMESTAMP WHERE id=? AND user_id=?")
            .params(v.documentId(),user).update();
    }
}
