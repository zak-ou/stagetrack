package io.stagetrack.application;

import io.stagetrack.user.UserRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class StatusTransactionTests {
    @Test
    void failedHistoryWriteRollsBackTheStatus(@Autowired JdbcClient db, @Autowired UserRepository users,
                                              @Autowired StatusHistory history, @Autowired ApplicationRepository apps) {
        var owner = users.create("Test", "Transaction", UUID.randomUUID()+"@example.org", "disabled").id();
        var company = UUID.randomUUID();
        db.sql("INSERT INTO stagetrack.companies(id,user_id,name) VALUES (?,?,?)")
            .params(company, owner, "Test").update();
        var app = apps.create(owner, new ApplicationInput(company, null, null, "Stage", ApplicationStatus.DRAFT,
            Channel.OTHER, Priority.LOW, null, null));

        // Invoke the service directly so the database, not MVC, rejects the oversized history note.
        var change = new StatusHistory.Change(ApplicationStatus.APPLIED, "a".repeat(2001), false);
        assertThatThrownBy(() -> history.change(owner, app.id(), change))
            .isInstanceOf(DataIntegrityViolationException.class);
        var reloaded = apps.get(owner, app.id());
        assertThat(reloaded.status()).isEqualTo(ApplicationStatus.DRAFT);
        assertThat(reloaded.appliedAt()).isNull();
        assertThat(history.history(owner, app.id())).isEmpty();
    }
}
