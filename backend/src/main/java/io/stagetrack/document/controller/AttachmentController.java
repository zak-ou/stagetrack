package io.stagetrack.document.controller;

import io.stagetrack.application.ApplicationRepository;
import io.stagetrack.common.domain.Inputs;
import io.stagetrack.document.entity.ApplicationDocument;
import io.stagetrack.document.repository.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.security.Principal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class AttachmentController {
    private final ApplicationRepository apps;
    private final DocumentRepository docs;
    private final AttachmentRepository links;

    public AttachmentController(ApplicationRepository apps,DocumentRepository docs,AttachmentRepository links) {
        this.apps=apps;
        this.docs=docs;
        this.links=links;
    }

    record Selection(@NotNull UUID documentVersionId) {}

    @GetMapping("/applications/{id}/documents")
    List<ApplicationDocument> documents(Principal p,@PathVariable UUID id,@RequestParam(defaultValue="false") boolean history) {
        UUID user=UUID.fromString(p.getName());
        apps.get(user,id);
        return links.list(user,id,false,history);
    }

    @GetMapping("/documents/{id}/applications")
    List<ApplicationDocument> applications(Principal p,@PathVariable UUID id,@RequestParam(defaultValue="false") boolean history) {
        UUID user=UUID.fromString(p.getName());
        docs.get(user,id);
        return links.list(user,id,true,history);
    }

    @Transactional
    @PostMapping("/applications/{id}/documents")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationDocument attach(Principal p,@PathVariable UUID id,@Valid @RequestBody Selection selection) {
        UUID user=UUID.fromString(p.getName());
        if (apps.lock(user,id).archivedAt()!=null) throw Inputs.bad("Candidature archivée.");
        var version=docs.version(user,selection.documentVersionId());
        if (docs.lock(user,version.documentId()).archivedAt()!=null) throw Inputs.bad("Document archivé.");
        return links.attach(user,id,version.id());
    }

    @DeleteMapping("/applications/{id}/documents/{attachmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void detach(Principal p,@PathVariable UUID id,@PathVariable UUID attachmentId) {
        links.detach(UUID.fromString(p.getName()),id,attachmentId);
    }
}
