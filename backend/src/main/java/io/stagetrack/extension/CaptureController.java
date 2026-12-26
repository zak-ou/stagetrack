package io.stagetrack.extension;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.stagetrack.application.ApplicationService;
import io.stagetrack.common.domain.Inputs;
import io.stagetrack.company.CompanyService;
import io.stagetrack.joboffer.*;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/extension/capture")
public class CaptureController {
    record Result(UUID offerId,UUID companyId,UUID applicationId,String match) {}
    record Candidate(UUID id,UUID companyId,String title,String name,String source,String sourceUrl) {}
    private final JdbcClient db;
    private final CompanyService companies;
    private final JobOfferService offers;
    private final ApplicationService applications;
    private final ObjectMapper json;

    CaptureController(JdbcClient db,CompanyService companies,JobOfferService offers,
                      ApplicationService applications,ObjectMapper json) {
        this.db=db;
        this.companies=companies;
        this.offers=offers;
        this.applications=applications;
        this.json=json;
    }

    private Result match(UUID user,Capture input,OfferUrl url) {
        Result possible=null;
        var rows=db.sql("""
            SELECT o.id,o.company_id,o.title,c.name,o.source,o.source_url FROM stagetrack.job_offers o
            JOIN stagetrack.companies c ON c.id=o.company_id AND c.user_id=o.user_id
            WHERE o.user_id=? ORDER BY o.updated_at DESC,o.id
            """).param(user).query(Candidate.class).list();
        for(var row:rows) {
            if(row.sourceUrl()!=null && !row.sourceUrl().isBlank()) {
                var old=OfferUrl.parse(row.sourceUrl());
                if(url.external()!=null && url.external().equals(old.external()) || url.value().equals(old.value()))
                    return new Result(row.id(),row.companyId(),null,"EXACT");
            }
            if(possible==null && input.company().strip().equalsIgnoreCase(row.name().strip())
                && input.title().strip().equalsIgnoreCase(row.title().strip()) && input.source().name().equals(row.source()))
                possible=new Result(row.id(),row.companyId(),null,"POSSIBLE");
        }
        return possible;
    }

    @PostMapping("/check-duplicate")
    Result check(Principal principal,@Valid @RequestBody Capture input) {
        Result found=match(UUID.fromString(principal.getName()),input,OfferUrl.parse(input.sourceUrl()));
        return found==null?new Result(null,null,null,"NONE"):found;
    }

    @PostMapping
    @Transactional
    public Result save(Principal principal,@Valid @RequestBody Capture input) {
        UUID user=UUID.fromString(principal.getName());
        var url=OfferUrl.parse(input.sourceUrl());
        // Serialize captures per account, including first-time creation of a company.
        db.sql("SELECT id FROM stagetrack.users WHERE id=? FOR UPDATE").param(user).query(UUID.class).single();
        ObjectNode fields=json.valueToTree(input);
        String fingerprint=ExtensionAuth.digest(fields.toString());
        var receipt=db.sql("""
            SELECT r.offer_id,o.company_id,r.application_id,r.fingerprint FROM stagetrack.capture_receipts r
            JOIN stagetrack.job_offers o ON o.id=r.offer_id WHERE r.user_id=? AND r.request_id=?
            """).params(user,input.requestId()).query((rs,i)->{
                if(!fingerprint.equals(rs.getString(4))) throw Inputs.bad("Requête déjà utilisée.");
                return new Result(rs.getObject(1,UUID.class),rs.getObject(2,UUID.class),rs.getObject(3,UUID.class),"SAVED");
            }).optional();
        if(receipt.isPresent()) return receipt.get();

        Result found=match(user,input,url);
        if(input.updateId()!=null && (found==null || !input.updateId().equals(found.offerId())))
            throw Inputs.bad("Correspondance modifiée. Vérifiez à nouveau.");
        if(found!=null && input.updateId()==null && !(input.distinct() && found.match().equals("POSSIBLE"))) return found;

        String name=input.company().strip();
        UUID company=db.sql("""
            SELECT id FROM stagetrack.companies WHERE user_id=? AND lower(trim(name))=lower(?)
            ORDER BY archived_at NULLS FIRST,created_at LIMIT 1
            """).params(user,name).query(UUID.class).optional()
            .orElseGet(()->companies.create(user,json.createObjectNode().put("name",name)).id());
        fields.retain("title","source","sourceUrl","location","description","requiredSkills","employmentType",
            "workMode","publishedAt","deadline");
        fields.put("companyId",company.toString()).put("sourceUrl",url.value()).put("title",input.title().strip());
        fields.properties().removeIf(entry->entry.getValue().isNull() || entry.getValue().asText().isBlank());
        JobOffer offer;
        if(input.updateId()==null) offer=offers.create(user,fields);
        else {
            if(!company.equals(found.companyId())) throw Inputs.bad("Entreprise différente. Ouvrez la fiche dans StageTrack.");
            offer=offers.update(user,input.updateId(),fields);
        }
        db.sql("UPDATE stagetrack.job_offers SET from_extension=true WHERE id=? AND user_id=?")
            .params(offer.id(),user).update();
        UUID app=null;
        if(input.createApplication()) {
            app=db.sql("SELECT id FROM stagetrack.applications WHERE user_id=? AND job_offer_id=? AND archived_at IS NULL ORDER BY created_at LIMIT 1")
                .params(user,offer.id()).query(UUID.class).optional().orElseGet(()->applications.create(user,json.createObjectNode()
                    .put("companyId",company.toString()).put("jobOfferId",offer.id().toString()).put("title",offer.title())).id());
        }
        db.sql("INSERT INTO stagetrack.capture_receipts(user_id,request_id,fingerprint,offer_id,application_id) VALUES(?,?,?,?,?)")
            .params(user,input.requestId(),fingerprint,offer.id(),app).update();
        return new Result(offer.id(),company,app,"SAVED");
    }
}
