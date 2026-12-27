package io.stagetrack.ai.parser;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import io.stagetrack.ai.prompt.Task;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ResultValidator {
    private final ObjectReader reader;
    public ResultValidator(ObjectMapper json){
        reader=json.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS,DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY);
    }

    private static ResponseStatusException invalid(){
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Réponse IA incomplète ou non vérifiable. Réessayez avec un autre modèle.");
    }

    public ObjectNode parse(Task task,String raw,String offer,String cv){
        if(raw==null || raw.length()>64000)throw invalid();
        JsonNode parsed;
        try{parsed=reader.readTree(raw);}catch(Exception ignored){throw invalid();}
        if(!(parsed instanceof ObjectNode result) || result.size()!=task.schema().get("properties").size())throw invalid();
        for(String key:task.texts)text(result.get(key),12000);
        boolean excluded=false;
        for(String key:task.lists){
            var values=result.path(key);
            if(!values.isArray() || values.size()>50)throw invalid();
            var verified=result.arrayNode();
            for(var value:values){
                String quote=text(value,1000);
                if(task==Task.JOB_ANALYSIS && !contains(offer,quote))throw invalid();
                if(task==Task.CV_ANALYSIS && !key.equals("suggestions") && !contains(cv,quote)){
                    excluded=true;
                    continue;
                }
                verified.add(quote);
            }
            result.set(key,verified);
        }
        if(excluded){
            result.put("summary","Analyse partielle. Les éléments impossibles à retrouver dans le CV ont été écartés.");
            result.putArray("suggestions");
        }
        if(task==Task.CV_MATCHING)score(result,offer,cv);
        return result;
    }

    private static String text(JsonNode value,int max){
        if(value==null || !value.isTextual() || value.asText().isBlank() || value.asText().length()>max)throw invalid();
        return value.asText();
    }
    private static String normalized(String s){return s.strip().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);}
    private static boolean contains(String source,String part){return normalized(source).contains(normalized(part));}

    private static void score(ObjectNode result,String offer,String cv){
        var criteria=result.path("criteria");
        if(!criteria.isArray() || criteria.size()>50)throw invalid();
        int matches=0,missing=0;
        Set<String> seen=new HashSet<>();
        for(var row:criteria){
            if(!row.isObject() || row.size()!=3 || !row.path("evidence").isTextual())throw invalid();
            String requirement=text(row.get("requirement"),500);
            if(!contains(offer,requirement)||!seen.add(normalized(requirement)))throw invalid();
            switch(text(row.get("status"),10)){
                case "MATCH" -> {
                    if(!contains(cv,text(row.get("evidence"),1000)))throw invalid();
                    matches++;
                }
                case "MISSING","UNKNOWN" -> {
                    if(!row.get("evidence").asText().isBlank())throw invalid();
                    if(row.get("status").asText().equals("MISSING"))missing++;
                }
                default -> throw invalid();
            }
        }
        if(matches+missing==0)result.putNull("score");
        else result.put("score",Math.round(100.0*matches/(matches+missing)));
    }
}
