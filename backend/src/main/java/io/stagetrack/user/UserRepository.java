package io.stagetrack.user;

import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepository {
    private final JdbcClient db;

    public UserRepository(JdbcClient db) {
        this.db = db;
    }

    public Optional<User> byEmail(String email) {
        return db.sql("SELECT * FROM stagetrack.users WHERE email = ?")
            .param(email).query(User.class).optional();
    }

    public Optional<User> active(UUID id, boolean lock) {
        return db.sql("SELECT * FROM stagetrack.users WHERE id = ? AND is_active" +
                (lock ? " FOR UPDATE" : ""))
            .param(id).query(User.class).optional();
    }

    public User create(String first, String last, String email, String hash) {
        UUID id = UUID.randomUUID();
        db.sql("INSERT INTO stagetrack.users(id, first_name, last_name, email, password_hash) VALUES (?,?,?,?,?)")
            .params(id, first, last, email, hash).update();
        return active(id, false).orElseThrow();
    }

    public void update(UUID id, String first, String last, String email) {
        db.sql("UPDATE stagetrack.users SET first_name=?, last_name=?, email_reminders=CASE WHEN email=? THEN email_reminders ELSE false END, email=?, updated_at=CURRENT_TIMESTAMP WHERE id=?")
            .params(first, last, email, email, id).update();
    }

    public void password(UUID id, String hash) {
        db.sql("UPDATE stagetrack.users SET password_hash=?, updated_at=CURRENT_TIMESTAMP WHERE id=?")
            .params(hash, id).update();
    }
}
