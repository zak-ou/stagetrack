package io.stagetrack.ai.repository;

import io.stagetrack.ai.config.AiConfig.Settings;
import io.stagetrack.ai.entity.Records.*;
import io.stagetrack.ai.dto.Request;
import io.stagetrack.ai.prompt.Task;
import io.stagetrack.common.domain.Inputs;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class AiRepository {
    private final JdbcClient db;
    private final Settings settings;

    public AiRepository(JdbcClient db,Settings settings){
        this.db=db;
        this.settings=settings;
    }

    public List<AiAnalysis> analyses(UUID user){
        return db.sql("SELECT * FROM stagetrack.ai_analyses WHERE user_id=? ORDER BY created_at DESC LIMIT 100")
            .param(user).query(AiAnalysis.class).list();
    }

    public AiAnalysis save(UUID user,Request req,Task task,String result){
        UUID id=UUID.randomUUID();
        db.sql("""
            INSERT INTO stagetrack.ai_analyses(id,user_id,job_offer_id,document_version_id,type,result,provider,model,prompt_version)
            VALUES(?,?,?,?,?,?,?,?,?)
            """).params(id,user,req.jobOfferId(),req.documentVersionId(),task.name(),result,settings.provider().name(),settings.model(),Task.VERSION).update();
        return db.sql("SELECT * FROM stagetrack.ai_analyses WHERE user_id=? AND id=?").params(user,id).query(AiAnalysis.class).single();
    }

    public void remove(UUID user,UUID id){
        if(db.sql("DELETE FROM stagetrack.ai_analyses WHERE user_id=? AND id=?").params(user,id).update()==0)throw Inputs.missing();
    }

    public List<AiGeneration> generations(UUID user){
        return db.sql("SELECT * FROM stagetrack.ai_generations WHERE user_id=? ORDER BY updated_at DESC LIMIT 100")
            .param(user).query(AiGeneration.class).list();
    }

    public AiGeneration generation(UUID user,UUID id){
        return db.sql("SELECT * FROM stagetrack.ai_generations WHERE user_id=? AND id=?")
            .params(user,id).query(AiGeneration.class).optional().orElseThrow(Inputs::missing);
    }

    public AiGeneration generate(UUID user,Request req,String type,String content){
        UUID id=UUID.randomUUID();
        db.sql("INSERT INTO stagetrack.ai_generations(id,user_id,application_id,type,content,language) VALUES(?,?,?,?,?,?)")
            .params(id,user,req.applicationId(),type,content,req.language().name()).update();
        return generation(user,id);
    }

    public AiGeneration edit(UUID user,UUID id,String content){
        if(db.sql("UPDATE stagetrack.ai_generations SET content=?,updated_at=CURRENT_TIMESTAMP WHERE user_id=? AND id=?")
            .params(content,user,id).update()==0)throw Inputs.missing();
        return generation(user,id);
    }

    public void deleteGeneration(UUID user,UUID id){
        if(db.sql("DELETE FROM stagetrack.ai_generations WHERE user_id=? AND id=?").params(user,id).update()==0)throw Inputs.missing();
    }

    public record ThreadView(AiConversation conversation,List<AiMessage> messages){}

    public List<AiConversation> list(UUID user,boolean interview){
        return db.sql("SELECT * FROM stagetrack.ai_conversations WHERE user_id=? AND interview=? ORDER BY updated_at DESC")
            .params(user,interview).query(AiConversation.class).list();
    }

    public ThreadView thread(UUID user,UUID id,boolean interview){
        var conversation=db.sql("SELECT * FROM stagetrack.ai_conversations WHERE user_id=? AND id=? AND interview=?")
            .params(user,id,interview).query(AiConversation.class).optional().orElseThrow(Inputs::missing);
        var messages=db.sql("SELECT * FROM stagetrack.ai_messages WHERE conversation_id=? ORDER BY position_number")
            .param(id).query(AiMessage.class).list();
        return new ThreadView(conversation,messages);
    }

    public void delete(UUID user,UUID id){
        if(db.sql("DELETE FROM stagetrack.ai_conversations WHERE user_id=? AND id=?").params(user,id).update()==0)throw Inputs.missing();
    }

    @Transactional
    public ThreadView create(UUID user,String title,Request interview,String first){
        UUID id=UUID.randomUUID();
        db.sql("""
            INSERT INTO stagetrack.ai_conversations(id,user_id,title,interview,job_offer_id,application_id,difficulty,category)
            VALUES(?,?,?,?,?,?,?,?)
            """).params(id,user,title,interview!=null,interview==null?null:interview.jobOfferId(),
                interview==null?null:interview.applicationId(),interview==null?null:interview.difficulty().name(),
                interview==null?null:interview.category().name()).update();
        if(first!=null)message(id,0,"ASSISTANT",first);
        return thread(user,id,interview!=null);
    }

    private void message(UUID id,int position,String role,String text){
        db.sql("INSERT INTO stagetrack.ai_messages(id,conversation_id,position_number,role,content) VALUES(?,?,?,?,?)")
            .params(UUID.randomUUID(),id,position,role,text).update();
    }

    @Transactional
    public ThreadView append(UUID user,ThreadView previous,String question,String reply){
        var thread=previous.conversation();
        UUID id=thread.id();
        if(db.sql("UPDATE stagetrack.ai_conversations SET updated_at=CURRENT_TIMESTAMP WHERE id=? AND user_id=?")
            .params(id,user).update()==0)throw Inputs.missing();
        int count=previous.messages().size();
        if(count!=thread(user,id,thread.interview()).messages().size())throw Inputs.bad("Discussion modifiée. Rechargez-la.");
        message(id,count,"USER",question);
        message(id,count+1,"ASSISTANT",reply);
        return thread(user,id,thread.interview());
    }
}
