package io.stagetrack;

import com.fasterxml.jackson.databind.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class DomainFixture {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    String bearer;
    String company;

    JsonNode call(String method, String path, Object data, int expected) throws Exception {
        var req = request(HttpMethod.valueOf(method), "/api/v1/" + path)
            .header("X-StageTrack","1").contentType("application/json");
        if (bearer != null) req.header("Authorization",bearer);
        if (data != null) req.content(json.writeValueAsBytes(data));
        var response = mvc.perform(req).andExpect(status().is(expected)).andReturn().getResponse();
        return json.readTree(response.getContentAsByteArray());
    }

    String create(String path, Object fields) throws Exception {
        return call("POST",path,fields,201).get("id").asText();
    }

    JsonNode get(String path) throws Exception {
        return call("GET",path,null,200);
    }

    void login() throws Exception {
        bearer = null;
        String email = UUID.randomUUID()+"@example.org";
        String pass = UUID.randomUUID().toString();
        create("auth/register", Map.of("firstName","Ali","lastName","Test","email",email,"password",pass));
        bearer = "Bearer " + call("POST","auth/login",Map.of("email",email,"password",pass),200)
            .get("accessToken").asText();
    }

    @BeforeEach
    void setup() throws Exception {
        login();
        company = create("companies",Map.of("name","Studio Delta","industry","Design"));
    }

    String contact() throws Exception {
        return create("companies/"+company+"/contacts",Map.of("firstName","Julia","lastName","Ruiz"));
    }

    String offer() throws Exception {
        return create("job-offers",Map.of("companyId",company,"title","Product designer",
            "workMode","REMOTE","employmentType","INTERNSHIP","publishedAt","2025-02-01"));
    }

}
