package io.stagetrack.ai.controller;

import io.stagetrack.ai.dto.Request;
import io.stagetrack.ai.entity.Records.*;
import io.stagetrack.ai.parser.LetterDocx;
import io.stagetrack.ai.prompt.Task;
import io.stagetrack.ai.repository.*;
import io.stagetrack.ai.repository.AiRepository.ThreadView;
import io.stagetrack.ai.service.Advisor;
import io.stagetrack.common.domain.Inputs;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ai")
public class AiController {
    private final Advisor advisor;
    private final AiRepository repo;
    private final UsageRepository usage;
    record Edit(@NotBlank @Size(max=16000) String content){}
    record Title(@NotBlank @Size(max=150) String title){}

    public AiController(Advisor advisor,AiRepository repo,UsageRepository usage){
        this.advisor=advisor;
        this.repo=repo;
        this.usage=usage;
    }

    private UUID owner(Principal p){return UUID.fromString(p.getName());}

    @PostMapping("/job-analysis")
    AiAnalysis offer(Principal p,@Valid @RequestBody Request input){
        return advisor.analyze(owner(p),input,Task.JOB_ANALYSIS);
    }

    @PostMapping("/cv-analysis")
    AiAnalysis resume(Principal p,@Valid @RequestBody Request input){
        return advisor.analyze(owner(p),input,Task.CV_ANALYSIS);
    }

    @PostMapping("/cv-matching")
    AiAnalysis match(Principal p,@Valid @RequestBody Request input){
        return advisor.analyze(owner(p),input,Task.CV_MATCHING);
    }

    @GetMapping("/analyses")
    List<AiAnalysis> analyses(Principal p){return repo.analyses(owner(p));}

    @DeleteMapping("/analyses/{id}")
    void remove(Principal p,@PathVariable UUID id){repo.remove(owner(p),id);}

    @PostMapping("/generate/cover-letter")
    AiGeneration letter(Principal p,@Valid @RequestBody Request input){return advisor.generate(owner(p),input,true);}

    @PostMapping("/generate/message")
    AiGeneration message(Principal p,@Valid @RequestBody Request input){return advisor.generate(owner(p),input,false);}

    @GetMapping("/generations")
    List<AiGeneration> generations(Principal p){return repo.generations(owner(p));}

    @PatchMapping("/generations/{id}")
    AiGeneration edit(Principal p,@PathVariable UUID id,@Valid @RequestBody Edit changes){
        return repo.edit(owner(p),id,changes.content());
    }

    @DeleteMapping("/generations/{id}")
    void forget(Principal p,@PathVariable UUID id){repo.deleteGeneration(owner(p),id);}

    @GetMapping("/generations/{id}/export")
    ResponseEntity<byte[]> export(Principal p,@PathVariable UUID id) throws java.io.IOException {
        var draft=repo.generation(owner(p),id);
        if(!draft.type().equals("COVER_LETTER"))throw Inputs.bad("Choisissez une lettre.");
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
            .header("Content-Disposition","attachment; filename=lettre.docx")
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
            .body(LetterDocx.export(draft.content()));
    }

    @GetMapping("/usage")
    UsageRepository.Summary usage(Principal p){return usage.usage(owner(p));}

    @PostMapping("/interviews")
    ThreadView interview(Principal p,@Valid @RequestBody Request input){return advisor.interview(owner(p),input);}

    @GetMapping("/interviews")
    List<AiConversation> sessions(Principal p){return repo.list(owner(p),true);}

    @GetMapping("/interviews/{id}")
    ThreadView simulation(Principal p,@PathVariable UUID id){return repo.thread(owner(p),id,true);}

    @PostMapping("/interviews/{id}/answer")
    ThreadView answer(Principal p,@PathVariable UUID id,@Valid @RequestBody Request input){
        return advisor.answer(owner(p),id,input,true);
    }

    @GetMapping("/conversations")
    List<AiConversation> list(Principal p){return repo.list(owner(p),false);}

    @PostMapping("/conversations")
    ThreadView start(Principal p,@Valid @RequestBody Title input){
        return repo.create(owner(p),input.title(),null,null);
    }

    @GetMapping("/conversations/{id}")
    ThreadView conversation(Principal p,@PathVariable UUID id){return repo.thread(owner(p),id,false);}

    @PostMapping("/conversations/{id}/messages")
    ThreadView chat(Principal p,@PathVariable UUID id,@Valid @RequestBody Request input){
        return advisor.answer(owner(p),id,input,false);
    }

    @DeleteMapping({"/conversations/{id}","/interviews/{id}"})
    void delete(Principal p,@PathVariable UUID id){repo.delete(owner(p),id);}
}
