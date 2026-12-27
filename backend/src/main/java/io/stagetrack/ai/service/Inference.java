package io.stagetrack.ai.service;

import com.fasterxml.jackson.databind.node.ObjectNode;
import io.stagetrack.ai.config.AiConfig.Settings;
import io.stagetrack.ai.provider.AIProvider;
import io.stagetrack.ai.prompt.Task;
import io.stagetrack.ai.repository.UsageRepository;
import io.stagetrack.ai.parser.ResultValidator;
import io.stagetrack.common.domain.Inputs;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class Inference {
    private final List<AIProvider> providers;
    private final Settings settings;
    private final ResultValidator validator;
    private final UsageRepository usage;

    public Inference(List<AIProvider> providers,Settings settings,ResultValidator validator,UsageRepository usage){
        this.providers=providers;
        this.settings=settings;
        this.validator=validator;
        this.usage=usage;
    }

    public ObjectNode run(UUID user,Task task,ObjectNode data){
        if(data.toString().length()>32000)throw Inputs.bad("Contexte trop long. Réduisez le texte ou démarrez une nouvelle discussion.");
        var provider=providers.stream().filter(p->p.vendor()==settings.provider()).findFirst()
            .orElseThrow(()->new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Fournisseur IA non installé."));
        UUID id=usage.reserve(user,task.name());
        AIProvider.Completion reply=null;
        boolean success=false;
        try{
            reply=provider.complete(task.system(),data.toString(),task.schema());
            var result=validator.parse(task,reply.json(),data.path("offer").asText(),data.path("cv").asText());
            success=true;
            return result;
        }finally{usage.finish(id,reply,success);}
    }
}
