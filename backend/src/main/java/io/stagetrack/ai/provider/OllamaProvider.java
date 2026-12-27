package io.stagetrack.ai.provider;

import com.fasterxml.jackson.databind.*;
import io.stagetrack.ai.config.AiConfig.*;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Component
public class OllamaProvider implements AIProvider {
    private final Settings settings;
    private final ObjectMapper mapper;
    private final HttpClient client;

    public OllamaProvider(Settings settings,ObjectMapper mapper) {
        this.settings=settings;
        this.mapper=mapper;
        client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(settings.timeoutSeconds())).build();
    }

    public Vendor vendor(){return Vendor.OLLAMA;}

    public Completion complete(String instructions,String data,JsonNode schema) {
        var endpoint=settings.endpoint();
        boolean local=Set.of("localhost","127.0.0.1","[::1]","ollama").contains(endpoint.getHost());
        if(!"https".equals(endpoint.getScheme()) && !local)
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"HTTPS requis pour ce fournisseur.");
        try {
            boolean plain=schema.path("properties").size()==1 && schema.path("properties").has("content");
            var body=new HashMap<String,Object>(Map.of("model",settings.model(),"stream",false,
                "messages",List.of(Map.of("role","system","content",instructions),Map.of("role","user","content",data)),
                "options",Map.of("temperature",0.1,"num_predict",settings.maxTokens(),"num_ctx",16384)));
            if(!plain)body.put("format",schema);
            var builder=HttpRequest.newBuilder(endpoint.resolve("/api/chat"))
                .timeout(Duration.ofSeconds(settings.timeoutSeconds())).header("Content-Type","application/json")
                .POST(HttpRequest.BodyPublishers.ofByteArray(mapper.writeValueAsBytes(body)));
            if(!settings.apiKey().isBlank())builder.header("Authorization","Bearer "+settings.apiKey());
            var response=client.send(builder.build(),HttpResponse.BodyHandlers.ofByteArray());
            if(response.statusCode()==429)throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Quota du fournisseur atteint.");
            if(response.statusCode()!=200 || response.body().length>500000)throw unavailable();
            var result=mapper.readTree(response.body());
            var content=result.path("message").path("content");
            if(!content.isTextual() || "length".equals(result.path("done_reason").asText()))
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Réponse incomplète du modèle.");
            String output=plain?mapper.createObjectNode().put("content",content.textValue()).toString():content.textValue();
            return new Completion(output,tokens(result,"prompt_eval_count"),tokens(result,"eval_count"));
        } catch(HttpTimeoutException e) {
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT,"Le modèle a mis trop de temps à répondre.");
        } catch(InterruptedException e) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch(java.io.IOException e) {throw unavailable();}
    }

    private Integer tokens(JsonNode node,String key){return node.path(key).isInt()?node.get(key).intValue():null;}
    private ResponseStatusException unavailable(){
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Modèle indisponible. Vérifiez le service et le modèle installés.");
    }
}
