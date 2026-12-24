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
class DomainTests {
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

    @Test
    void companyContactsAndLinkedRecords() throws Exception {
        String path = "companies/"+company;
        call("PATCH",path,Map.of("location","Rennes"),200);
        assertThat(get(path).get("location").asText()).isEqualTo("Rennes");
        String recruiter = contact();
        call("PATCH","contacts/"+recruiter,Map.of("email","test@example.org"),200);
        assertThat(get(path+"/contacts").at("/items/0/email").asText()).isEqualTo("test@example.org");
        call("DELETE","contacts/"+recruiter,null,204);
        assertThat(get(path+"/contacts").get("total").asInt()).isZero();
        String offer = offer();
        String linked = contact();
        String app = create("applications",Map.of("companyId",company,"contactId",linked,
            "jobOfferId",offer,"title","Design","priority","HIGH"));
        call("DELETE","contacts/"+linked,null,409);
        assertThat(get("applications/"+app).get("companyName").asText()).isEqualTo("Studio Delta");
        assertThat(get("applications/"+app).get("contactName").asText()).isEqualTo("Julia Ruiz");
        assertThat(get("applications/"+app).get("jobOfferTitle").asText()).isEqualTo("Product designer");
        assertThat(get("applications/"+app).at("/allowedStatuses/0").asText()).isEqualTo("APPLIED");
        assertThat(get("applications?companyId="+company+"&status=DRAFT&priority=HIGH&employmentType=INTERNSHIP")
            .at("/items/0/id").asText()).isEqualTo(app);
        call("PATCH","job-offers/"+offer,Map.of("location","Paris"),200);
        assertThat(get("job-offers?workMode=REMOTE&employmentType=INTERNSHIP").at("/items/0/location")
            .asText()).isEqualTo("Paris");
        for (String item : List.of(path,"job-offers/"+offer,"applications/"+app)) {
            String list = item.split("/")[0];
            call("DELETE",item,null,204);
            assertThat(get(list).get("total").asInt()).isZero();
            assertThat(get(list+"?archived=true").get("total").asInt()).isOne();
            assertThat(get("applications/"+app).get("jobOfferId").asText()).isEqualTo(offer);
            call("POST",item+"/restore",null,204);
            assertThat(get(list).get("total").asInt()).isOne();
        }
    }

    @Test
    void spontaneousHistoryAndCorrection() throws Exception {
        String path = "applications/"+create("applications",Map.of("title","Java","companyId",company));
        assertThat(get(path).get("jobOfferId").isNull()).isTrue();
        call("PATCH",path,Map.of("notes","Relance"),200);
        call("PATCH",path,Map.of("status","ACCEPTED"),400);
        call("PATCH",path+"/status",Map.of("status","APPLIED"),200);
        call("PATCH",path+"/status",Map.of("status","DRAFT"),400);
        call("PATCH",path+"/status",Map.of("status","DRAFT","correction",true),400);
        call("PATCH",path+"/status",Map.of("status","DRAFT","correction",true,"notes","Erreur"),200);
        var history = get(path+"/history");
        assertThat(history.size()).isEqualTo(3);
        assertThat(history.at("/0/newStatus").asText()).isEqualTo("DRAFT");
        assertThat(history.at("/2/previousStatus").asText()).isEqualTo("APPLIED");
        assertThat(history.at("/2/correction").asBoolean()).isTrue();
        assertThat(get(path).get("status").asText()).isEqualTo("DRAFT");
    }

    @Test
    void searchAndPagination() throws Exception {
        create("companies",Map.of("name","Studio Alpha"));
        create("companies",Map.of("name","Atelier"));
        var page = get("companies?q=STUDIO&size=1&page=1&sort=name&direction=asc");
        assertThat(page.get("total").asInt()).isEqualTo(2);
        assertThat(page.at("/items/0/name").asText()).isEqualTo("Studio Delta");
        call("GET","companies?size=101",null,400);
        call("GET","companies?sort=unknown",null,400);
        call("GET","applications?status=UNKNOWN",null,400);
    }

    @Test
    void isolationAndIncompatibleLinks() throws Exception {
        String offer = offer();
        String contact = contact();
        String second = create("companies",Map.of("name","Other"));
        String app = create("applications",Map.of("title","Audit","companyId",company));
        call("POST","applications",Map.of("title","A","companyId",second,"jobOfferId",offer),400);
        call("PATCH","applications/"+app,Map.of("companyId",second,"contactId",contact),400);
        login();
        assertThat(get("companies").get("total").asInt()).isZero();
        for (String path : List.of("companies/"+company,"applications/"+app,"job-offers/"+offer)) {
            call("GET",path,null,404);
            call("PATCH",path,Map.of(),404);
            call("DELETE",path,null,404);
            call("POST",path+"/restore",null,404);
        }
        call("GET","companies/"+company+"/contacts",null,404);
        call("DELETE","contacts/"+contact,null,404);
        call("GET","applications/"+app+"/history",null,404);
        call("PATCH","applications/"+app+"/status",Map.of("status","APPLIED"),404);
        call("POST","job-offers",Map.of("title","A","companyId",company),404);
        String own = create("companies",Map.of("name","Own"));
        call("POST","applications",Map.of("title","A","companyId",own,"contactId",contact),404);
        call("POST","applications",Map.of("title","A","companyId",own,"jobOfferId",offer),404);
    }

    @Test
    void invalidInput() throws Exception {
        call("POST","companies",Map.of("name","A","website","javascript:alert(1)"),400);
        call("POST","companies",Map.of("name","A","userId",UUID.randomUUID()),400);
        call("POST","companies/"+company+"/contacts",Map.of("firstName","A","lastName","B","email","invalid"),400);
        call("POST","job-offers",Map.of("companyId",company,"title","A","workMode","UNKNOWN"),400);
        call("POST","job-offers",Map.of("companyId",company,"title","A",
            "publishedAt","2026-02-02","deadline","2026-02-01"),400);
        call("POST","applications",Map.of("companyId",company,"title","A","appliedAt","2025-02-30"),400);
    }
}
