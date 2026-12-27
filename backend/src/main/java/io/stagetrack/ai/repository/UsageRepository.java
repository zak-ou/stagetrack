package io.stagetrack.ai.repository;

import io.stagetrack.ai.config.AiConfig.Settings;
import io.stagetrack.ai.entity.Records.AiUsage;
import io.stagetrack.ai.provider.AIProvider.Completion;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class UsageRepository {
    private final JdbcClient db;
    private final Settings config;
    private final Clock clock;

    public UsageRepository(JdbcClient db,Settings config,Clock clock){
        this.db=db;
        this.config=config;
        this.clock=clock;
    }

    public record Summary(int used,int limit,String provider,String model,List<AiUsage> recent) {}

    private int count(UUID user){
        return db.sql("SELECT count(*) FROM stagetrack.ai_usage WHERE user_id=? AND created_at>=?")
            .params(user,LocalDate.now(clock).atStartOfDay().atOffset(ZoneOffset.UTC)).query(Integer.class).single();
    }

    public Summary usage(UUID user){
        var recent=db.sql("SELECT * FROM stagetrack.ai_usage WHERE user_id=? ORDER BY created_at DESC LIMIT 20")
            .param(user).query(AiUsage.class).list();
        return new Summary(count(user),config.dailyLimit(),config.provider().name(),config.model(),recent);
    }

    @Transactional
    public UUID reserve(UUID user,String feature){
        db.sql("SELECT id FROM stagetrack.users WHERE id=? FOR UPDATE").param(user).query(UUID.class).single();
        if(count(user)>=config.dailyLimit())throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Quota IA quotidien atteint. Réinitialisation à minuit UTC.");
        UUID id=UUID.randomUUID();
        db.sql("INSERT INTO stagetrack.ai_usage(id,user_id,feature,provider,model,status) VALUES(?,?,?,?,?,'PENDING')")
            .params(id,user,feature,config.provider().name(),config.model()).update();
        return id;
    }

    public void finish(UUID id,Completion reply,boolean success){
        db.sql("UPDATE stagetrack.ai_usage SET status=?,input_tokens=?,output_tokens=? WHERE id=?")
            .params(success?"SUCCESS":"FAILED",reply==null?null:reply.inputTokens(),reply==null?null:reply.outputTokens(),id).update();
    }
}
