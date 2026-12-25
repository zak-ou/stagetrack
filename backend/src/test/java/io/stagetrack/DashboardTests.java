package io.stagetrack;

import java.util.*;
import java.time.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import static org.assertj.core.api.Assertions.assertThat;

class DashboardTests extends DomainFixture {
    @Autowired JdbcClient db;

    @Test
    void statisticsAndHistory() throws Exception {
        String job = offer();
        String id = create("applications", Map.of("companyId",company,"title","Design","jobOfferId",job));
        for (String status : List.of("APPLIED","INTERVIEW","OFFER_RECEIVED","ACCEPTED"))
            call("PATCH","applications/"+id+"/status",Map.of("status",status),200);
        create("applications", Map.of("companyId",company,"title","Other","status","APPLIED"));
        var summary = get("dashboard/summary?period=7");
        assertThat(summary.path("total").asInt()).isEqualTo(2);
        assertThat(summary.path("accepted").asInt()).isOne();
        assertThat(summary.path("sent").asInt()).isOne();
        assertThat(summary.path("active").asInt()).isOne();
        assertThat(summary.path("pending").asInt()).isOne();
        assertThat(summary.path("responseRate").asDouble()).isEqualTo(50);
        assertThat(summary.path("acceptanceRate").asDouble()).isEqualTo(100);
        var funnel = get("dashboard/conversion-funnel?period=30");
        assertThat(funnel.at("/0/total").asInt()).isEqualTo(2);
        assertThat(funnel.at("/1/total").asInt()).isZero();
        assertThat(funnel.at("/2/total").asInt()).isOne();
        assertThat(funnel.at("/3/total").asInt()).isOne();
        assertThat(funnel.at("/4/total").asInt()).isOne();
        assertThat(get("dashboard/top-companies").at("/0/total").asInt()).isEqualTo(2);
        assertThat(get("dashboard/employment-types").size()).isEqualTo(2);
        assertThat(get("dashboard/application-trends").at("/0/total").asInt()).isEqualTo(2);
        assertThat(get("dashboard/status-distribution").size()).isEqualTo(2);
        var events = get("dashboard/recent-activity?period=90");
        assertThat(events.size()).isEqualTo(8);
        assertThat(events.toString()).contains("STATUS","APPLICATION","COMPANY","OFFER");
        call("PATCH","applications/"+id+"/status",Map.of("status","REJECTED","correction",true,"notes","Erreur"),200);
        assertThat(get("dashboard/conversion-funnel").at("/4/total").asInt()).isZero();
        call("DELETE","applications/"+id,null,204);
        assertThat(get("dashboard/summary").path("total").asInt()).isOne();
        assertThat(get("dashboard/conversion-funnel").at("/2/total").asInt()).isZero();
    }

    @Test
    void customPeriodAndIsolation() throws Exception {
        String id = create("applications", Map.of("companyId",company,"title","Private","status","APPLIED"));
        db.sql("UPDATE stagetrack.applications SET created_at=? WHERE id=?")
            .params(OffsetDateTime.parse("2020-06-30T23:59:59Z"), UUID.fromString(id)).update();
        assertThat(get("dashboard/summary?period=90").path("total").asInt()).isZero();
        String custom = "?period=custom&from=2020-06-30&to=2020-06-30";
        assertThat(get("dashboard/summary"+custom).path("total").asInt()).isOne();
        assertThat(get("dashboard/application-trends"+custom).at("/0/week").asText()).isEqualTo("2020-06-29");
        call("GET","dashboard/summary?period=custom&from=2025-01-02&to=2025-01-01",null,400);
        call("GET","dashboard/summary?period=10",null,400);
        login();
        var empty = get("dashboard/summary");
        assertThat(empty.get("total").asInt()).isZero();
        assertThat(empty.get("acceptanceRate").asDouble()).isZero();
        assertThat(empty.get("responseRate").asDouble()).isZero();
        for (String endpoint : List.of("recent-activity","top-companies","application-trends","employment-types","status-distribution"))
            assertThat(get("dashboard/"+endpoint).size()).isZero();
        assertThat(get("dashboard/conversion-funnel").at("/0/total").asInt()).isZero();
        bearer = null;
        call("GET","dashboard/summary",null,401);
    }
}
