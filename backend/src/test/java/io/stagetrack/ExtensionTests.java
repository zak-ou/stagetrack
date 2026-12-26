package io.stagetrack;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;
import java.security.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ExtensionTests extends DomainFixture {
    @Autowired JdbcClient db;
    private static final String STATE="s".repeat(43), VERIFIER="v".repeat(43);
    private static final String TOKEN="extension/auth/token", CAPTURE="extension/capture";

    Map<String,String> grant() throws Exception {
        String challenge=Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(VERIFIER.getBytes()));
        String code=call("POST","extension/authorize",Map.of("challenge",challenge,"state",STATE),200).get("code").asText();
        return new HashMap<>(Map.of("code",code,"state",STATE,"verifier",VERIFIER));
    }

    JsonNode connect() throws Exception {
        var request=grant();
        var pair=call("POST",TOKEN,request,200);
        call("POST",TOKEN,request,401);
        bearer="Bearer "+pair.get("access").asText();
        return pair;
    }

    @Test void scopeRotationLogoutAndWebRevocation() throws Exception {
        String web=bearer;
        var request=grant();
        request.put("state","z".repeat(43));
        call("POST",TOKEN,request,401);
        request.put("state",STATE);
        request.put("verifier","z".repeat(43));
        call("POST",TOKEN,request,401);
        db.sql("UPDATE stagetrack.extension_codes SET expires_at=CURRENT_TIMESTAMP").update();
        request.put("verifier",VERIFIER);
        call("POST",TOKEN,request,401);
        var pair=connect();
        for(String path:List.of("users/me","extension/sessions","documents","applications","job-offers"))call("GET",path,null,403);
        var refresh=Map.of("refresh",pair.get("refresh").asText());
        mvc.perform(post("/api/v1/auth/refresh").cookie(new jakarta.servlet.http.Cookie("refresh",refresh.get("refresh")))
            .header("X-StageTrack","1")).andExpect(status().isUnauthorized());
        var next=call("POST","extension/auth/refresh",refresh,200);
        call("POST","extension/auth/refresh",refresh,401);
        call("POST",CAPTURE,offerFields(),401);
        bearer=web;
        String id=get("extension/sessions").get(0).get("id").asText();
        call("DELETE","extension/sessions/"+id,null,200);
        bearer="Bearer "+next.get("access").asText();
        call("POST",CAPTURE,offerFields(),401);
        bearer=web;
        var last=connect();
        call("POST","extension/auth/logout",Map.of("refresh",last.get("refresh").asText()),200);
        call("POST",CAPTURE,offerFields(),401);
    }

    Map<String,Object> offerFields(){
        return new HashMap<>(Map.of("title","Java","company","Studio Delta","source","LINKEDIN",
            "sourceUrl","https://www.linkedin.com/jobs/view/123?utm_source=abc#x","requestId",UUID.randomUUID(),"createApplication",true));
    }

    @Test void captureReplayDuplicateUpdateAndIsolation() throws Exception {
        String web=bearer;
        var body=offerFields();
        call("POST",CAPTURE,body,403);
        connect();
        var saved=call("POST",CAPTURE,body,200);
        assertThat(saved.get("companyId").asText()).isEqualTo(company);
        assertThat(call("POST",CAPTURE,body,200)).isEqualTo(saved);
        body.put("title","Java senior");
        call("POST",CAPTURE,body,400);
        body.put("requestId",UUID.randomUUID());
        body.put("sourceUrl","https://fr.linkedin.com/jobs/search/?currentJobId=123");
        assertThat(call("POST",CAPTURE+"/check-duplicate",body,200).get("match").asText()).isEqualTo("EXACT");
        body.put("updateId",saved.get("offerId").asText());
        assertThat(call("POST",CAPTURE,body,200).get("applicationId")).isEqualTo(saved.get("applicationId"));
        body.remove("updateId");
        body.put("requestId",UUID.randomUUID());
        body.put("sourceUrl","https://www.linkedin.com/jobs/view/567");
        assertThat(call("POST",CAPTURE,body,200).get("match").asText()).isEqualTo("POSSIBLE");
        body.put("company","Different");
        assertThat(call("POST",CAPTURE+"/check-duplicate",body,200).get("match").asText()).isEqualTo("NONE");
        bearer=web;
        assertThat(get("applications").get("items").get(0).get("status").asText()).isEqualTo("DRAFT");
        assertThat(get("job-offers").get("items").get(0).get("fromExtension").asBoolean()).isTrue();
        login();
        connect();
        var other=offerFields();
        assertThat(call("POST",CAPTURE+"/check-duplicate",other,200).get("match").asText()).isEqualTo("NONE");
        other.put("updateId",saved.get("offerId").asText());
        call("POST",CAPTURE,other,400);
        other.remove("updateId");
        assertThat(call("POST",CAPTURE,other,200).get("offerId")).isNotEqualTo(saved.get("offerId"));
        other.put("sourceUrl","javascript:alert(1)");
        call("POST",CAPTURE,other,400);
    }
}
