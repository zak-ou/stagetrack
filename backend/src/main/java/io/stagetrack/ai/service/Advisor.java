package io.stagetrack.ai.service;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import io.stagetrack.ai.dto.Request;
import io.stagetrack.ai.entity.Records.*;
import io.stagetrack.ai.parser.CvText;
import io.stagetrack.ai.prompt.Task;
import io.stagetrack.ai.repository.AiRepository;
import io.stagetrack.ai.repository.AiRepository.ThreadView;
import io.stagetrack.application.ApplicationRepository;
import io.stagetrack.calendar.EventRepository;
import io.stagetrack.common.domain.Inputs;
import io.stagetrack.document.repository.DocumentRepository;
import io.stagetrack.joboffer.JobOfferRepository;
import io.stagetrack.user.UserRepository;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class Advisor {
    private final Inference ai;
    private final AiRepository history;
    private final JobOfferRepository offers;
    private final ApplicationRepository applications;
    private final CvText cv;
    private final UserRepository users;
    private final EventRepository events;
    private final DocumentRepository documents;
    private final ObjectMapper json;

    public Advisor(Inference ai,AiRepository history,JobOfferRepository offers,ApplicationRepository applications,
            CvText cv,UserRepository users,EventRepository events,DocumentRepository documents,ObjectMapper json){
        this.ai=ai;
        this.history=history;
        this.offers=offers;
        this.applications=applications;
        this.cv=cv;
        this.users=users;
        this.events=events;
        this.documents=documents;
        this.json=json;
    }

    private ObjectNode context(UUID owner,UUID app,UUID offerId){
        var data=json.createObjectNode();
        if(app!=null){
            var record=applications.get(owner,app);
            if(offerId!=null && !offerId.equals(record.jobOfferId()))throw Inputs.bad("Offre incompatible avec cette candidature.");
            offerId=record.jobOfferId();
            data.put("poste",record.title()).put("company",record.companyName()).put("status",record.status().name());
            if(record.appliedAt()!=null)data.put("appliedAt",record.appliedAt().toString());
        }
        if(offerId!=null){
            var offer=offers.get(owner,offerId);
            String facts=offer.title()+"\n"+Objects.toString(offer.description(),"")+"\n"+Objects.toString(offer.requiredSkills(),"");
            data.put("offer",CvText.redact(facts)).put("company",offer.companyName());
        }
        return data;
    }

    private void version(UUID owner,Request input,ObjectNode data){
        if(input.documentVersionId()!=null)data.put("cv",cv.read(owner,input.documentVersionId(),input.consent()));
    }

    public AiAnalysis analyze(UUID user,Request input,Task task){
        if(input.applicationId()!=null || (task!=Task.CV_ANALYSIS)!=(input.jobOfferId()!=null)
            || (task!=Task.JOB_ANALYSIS)!=(input.documentVersionId()!=null))
            throw Inputs.bad("Sélectionnez les sources correspondant à cette analyse.");
        var data=context(user,null,input.jobOfferId());
        if(input.jobOfferId()!=null && data.path("offer").asText().lines().count()<2)
            throw Inputs.bad("Complétez la description ou les compétences de l’offre.");
        version(user,input,data);
        return history.save(user,input,task,ai.run(user,task,data).toString());
    }

    public AiGeneration generate(UUID user,Request input,boolean letter){
        var data=context(user,input.applicationId(),input.jobOfferId());
        if(letter && (!data.has("offer") || input.documentVersionId()==null))
            throw Inputs.bad("Choisissez une offre et une version de CV.");
        if(!letter && input.type()==null)throw Inputs.bad("Sélectionnez un modèle de message.");
        if(!letter && data.isEmpty() && (input.question()==null || input.question().isBlank()))
            throw Inputs.bad("Précisez le contexte du message.");
        version(user,input,data);
        String type=letter?"COVER_LETTER":input.type().name();
        data.put("type",type).put("language",input.language().name()).put("tone",input.tone().name());
        if(!letter)data.put("objectif",switch(input.type()){
            case APPLICATION_EMAIL -> "Présenter ma candidature au poste par email.";
            case FOLLOW_UP -> "Demander poliment des nouvelles de ma candidature.";
            case LINKEDIN_MESSAGE -> "Prise de contact LinkedIn courte.";
            case THANK_YOU_MESSAGE -> "Remercier après un entretien.";
            case INQUIRY -> "Demander des informations sur le poste.";
            case SPONTANEOUS -> "Proposer ma candidature spontanée.";
        });
        if(input.question()!=null)data.put("question",CvText.redact(input.question()));
        var profile=users.active(user,false).orElseThrow(Inputs::missing);
        String draft=ai.run(user,letter?Task.COVER_LETTER:Task.MESSAGE,data).get("content").asText();
        return history.generate(user,input,type,draft.strip()+"\n\n"+profile.firstName()+" "+profile.lastName());
    }

    public ThreadView interview(UUID user,Request input){
        var data=context(user,input.applicationId(),input.jobOfferId());
        if(data.isEmpty())throw Inputs.bad("Choisissez une candidature ou une offre.");
        data.put("difficulty",input.difficulty().name()).put("category",input.category().name());
        var first=ai.run(user,Task.INTERVIEW,data);
        String title=input.category()+" · "+input.difficulty()+" · "+data.path("company").asText();
        return history.create(user,title.substring(0,Math.min(title.length(),150)),input,first.toString());
    }

    private String agenda(UUID owner,String type,String timing){
        var page=events.list(owner,Map.of("type",type,"timing",timing,"size","20"));
        if(page.total()==0)return "Aucun événement planifié.";
        return page.items().stream().map(event->event.title()+" · "+event.startAt()+
            (event.applicationId()==null?"":" · "+applications.get(owner,event.applicationId()).title()))
            .collect(Collectors.joining("\n"))+(page.total()>20?"\nVoir le calendrier pour la suite.":"");
    }

    private String best(UUID user,UUID offerId){
        if(offerId==null)return "Choisissez une offre pour comparer vos analyses enregistrées.";
        offers.get(user,offerId);
        Map<UUID,Integer> scores=new LinkedHashMap<>();
        for(var row:history.analyses(user)){
            if(!row.type().equals("CV_MATCHING") || !offerId.equals(row.jobOfferId()))continue;
            try{
                var score=json.readTree(row.result()).path("score");
                if(score.isNumber())scores.putIfAbsent(row.documentVersionId(),score.asInt());
            }catch(java.io.IOException e){throw Inputs.bad("Historique illisible.");}
        }
        if(scores.isEmpty())return "Comparez d’abord vos versions de CV à cette offre dans Comparaison.";
        var top=Collections.max(scores.entrySet(),Map.Entry.comparingByValue());
        var v=documents.version(user,top.getKey());
        return "Parmi les comparaisons enregistrées, "+documents.get(user,v.documentId()).name()+" v"+v.versionNumber()+
            " obtient le meilleur score indicatif ("+top.getValue()+"/100). Vérifiez que l’offre est toujours à jour.";
    }

    private String local(UUID owner,Request input,String text){
        String q=text.toLowerCase(Locale.ROOT);
        if(q.contains("meilleur cv") || q.contains("cv correspond") || q.contains("best cv"))return best(owner,input.jobOfferId());
        if(q.matches("(?s).*(quelles?|quand|qui|liste|dois.je|which|when|mes ).*relanc.*"))
            return "Relances en retard (UTC)\n"+agenda(owner,"FOLLOW_UP","overdue")+"\n\nProchaines relances (UTC)\n"+agenda(owner,"FOLLOW_UP","upcoming");
        if(q.matches("(?s).*(quels?|quand|liste|mes |which|when).*entretiens?.*"))
            return "Entretiens à préparer (UTC)\n"+agenda(owner,"INTERVIEW","upcoming");
        return null;
    }

    public ThreadView answer(UUID user,UUID id,Request input,boolean interview){
        ThreadView view=history.thread(user,id,interview);
        String question=input.question();
        if(question==null || question.isBlank())throw Inputs.bad("Saisissez un message.");
        var thread=view.conversation();
        if(!interview && input.documentVersionId()!=null)documents.version(user,input.documentVersionId());
        var data=interview?context(user,thread.applicationId(),thread.jobOfferId()):context(user,input.applicationId(),input.jobOfferId());
        String reply=interview?null:local(user,input,question);
        if(reply==null){
            if(interview)data.put("category",thread.category()).put("difficulty",thread.difficulty());
            else version(user,input,data);
            var messages=data.putArray("history");
            var previous=view.messages();
            for(var msg:previous.subList(Math.max(0,previous.size()-6),previous.size())){
                String value=msg.content();
                if(value.startsWith("Relances en retard (UTC)") || value.startsWith("Entretiens à préparer (UTC)") || value.startsWith("Parmi les comparaisons"))continue;
                messages.addObject().put("role",msg.role()).put("text",CvText.redact(value.substring(0,Math.min(1800,value.length()))));
            }
            data.put("question",CvText.redact(question));
            var result=ai.run(user,interview?Task.ANSWER:Task.CHAT,data);
            reply=interview?result.toString():result.get("content").asText();
        }
        return history.append(user,view,question,reply);
    }
}
