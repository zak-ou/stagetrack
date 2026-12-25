package io.stagetrack;

import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class BoardTests extends DomainFixture {
    @Test
    void cardsArePrivateAndUseTheSameTransitionRules() throws Exception {
        String path = "applications?view=board";
        call("PATCH","companies/"+company,Map.of("logoUrl","https://example.org/logo.svg"),200);
        String id = create("applications",Map.of("companyId",company,"title","Stage","jobOfferId",offer(),"notes","secret"));
        var row = get(path).at("/items/0");
        assertThat(row.get("logoUrl").asText()).endsWith("logo.svg");
        assertThat(row.get("employmentType").asText()).isEqualTo("INTERNSHIP");
        assertThat(row.has("notes")).isFalse();
        assertThat(row.get("status").asText()).isEqualTo("DRAFT");
        String item = "applications/"+id;
        call("PATCH",item+"/status",Map.of("status","ACCEPTED"),400);
        call("PATCH",item+"/status",Map.of("status","APPLIED"),200);
        assertThat(get(path).at("/items/0/status").asText()).isEqualTo("APPLIED");
        assertThat(get(item+"/history").size()).isEqualTo(2);
        String original = bearer;
        login();
        assertThat(get(path).get("total").asInt()).isZero();
        bearer = original;
        call("DELETE",item,null,204);
        assertThat(get(path+"&archived=all").get("total").asInt()).isZero();
    }
}
