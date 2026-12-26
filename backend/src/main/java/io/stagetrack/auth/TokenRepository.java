package io.stagetrack.auth;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class TokenRepository {
    private final JdbcClient db;

    TokenRepository(JdbcClient db) {
        this.db = db;
    }

    void save(RefreshToken token,UUID extension) {
        db.sql("INSERT INTO stagetrack.refresh_tokens(id,user_id,token_hash,expires_at,extension_session_id) VALUES (?,?,?,?,?)")
            .params(token.id(), token.userId(), token.tokenHash(), java.sql.Timestamp.from(token.expiresAt()),extension).update();
    }

    UUID extensionId(String digest) {
        return db.sql("SELECT extension_session_id FROM stagetrack.refresh_tokens WHERE token_hash=? AND extension_session_id IS NOT NULL")
            .param(digest).query(UUID.class).optional().orElse(null);
    }

    UUID owner(String hash) {
        return db.sql("SELECT user_id FROM stagetrack.refresh_tokens WHERE token_hash=?")
            .param(hash).query(UUID.class).optional().orElseThrow(Credentials::denied);
    }

    boolean revoke(String hash) {
        return db.sql("""
            UPDATE stagetrack.refresh_tokens SET revoked_at=CURRENT_TIMESTAMP
            WHERE token_hash=? AND revoked_at IS NULL AND expires_at>CURRENT_TIMESTAMP
            """).param(hash).update() == 1;
    }

    void revokeAll(UUID user) {
        db.sql("UPDATE stagetrack.refresh_tokens SET revoked_at=CURRENT_TIMESTAMP WHERE user_id=? AND revoked_at IS NULL")
            .param(user).update();
    }

    boolean active(UUID session, UUID user, String role) {
        return db.sql("""
            SELECT count(*) FROM stagetrack.refresh_tokens t JOIN stagetrack.users u ON u.id=t.user_id
            WHERE t.id=? AND u.id=? AND (CASE WHEN t.extension_session_id IS NULL THEN u.role ELSE 'CAPTURE' END)=? AND u.is_active
              AND t.revoked_at IS NULL AND t.expires_at>CURRENT_TIMESTAMP
            """).params(session, user, role).query(Integer.class).single() == 1;
    }
}
