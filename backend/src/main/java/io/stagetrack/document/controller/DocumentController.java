package io.stagetrack.document.controller;

import com.fasterxml.jackson.databind.node.ObjectNode;
import io.stagetrack.common.domain.*;
import io.stagetrack.document.dto.Metadata;
import io.stagetrack.document.entity.*;
import io.stagetrack.document.mapper.FileResponse;
import io.stagetrack.document.repository.DocumentRepository;
import io.stagetrack.document.service.DocumentService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
public class DocumentController {
    private final DocumentService service;
    private final DocumentRepository repo;

    public DocumentController(DocumentService service, DocumentRepository repo) {
        this.service=service;
        this.repo=repo;
    }

    private UUID owner(Principal p) { return UUID.fromString(p.getName()); }

    @GetMapping("/documents/limits")
    Map<String,Long> limits(@Value("${documents.max-bytes}") long max) { return Map.of("maxBytes",max); }

    @GetMapping("/documents")
    Page<Document> list(Principal p,@RequestParam Map<String,String> params) { return repo.list(owner(p),params); }

    @GetMapping("/documents/{id}")
    Document get(Principal p,@PathVariable UUID id) { return repo.get(owner(p),id); }

    @PostMapping(value="/documents",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    Document create(Principal p,@Valid @ModelAttribute Metadata metadata,@RequestParam MultipartFile file,
                    @RequestParam(required=false) String notes) {
        return service.create(owner(p),metadata,file,notes);
    }

    @PatchMapping("/documents/{id}")
    Document edit(Principal p,@PathVariable UUID id,@RequestBody ObjectNode changes) {
        return service.edit(owner(p),id,changes);
    }

    @DeleteMapping("/documents/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void archive(Principal p,@PathVariable UUID id) { repo.archive(owner(p),id,true); }

    @PostMapping("/documents/{id}/restore")
    Document restore(Principal p,@PathVariable UUID id) {
        repo.archive(owner(p),id,false);
        return get(p,id);
    }

    @GetMapping("/documents/{id}/versions")
    List<DocumentVersion> versions(Principal p,@PathVariable UUID id) { return repo.versions(owner(p),id); }

    @PostMapping(value="/documents/{id}/versions",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    DocumentVersion append(Principal p,@PathVariable UUID id,@RequestParam MultipartFile file,
                           @RequestParam(required=false) String notes) {
        return service.append(owner(p),id,file,notes);
    }

    @GetMapping("/document-versions/{id}/download")
    ResponseEntity<byte[]> download(Principal p,@PathVariable UUID id) {
        var version=repo.version(owner(p),id);
        return FileResponse.of(version,service.read(version),false);
    }

    @GetMapping("/document-versions/{id}/preview")
    ResponseEntity<byte[]> preview(Principal p,@PathVariable UUID id) {
        var version=repo.version(owner(p),id);
        if (!"application/pdf".equals(version.mimeType())) throw Inputs.bad("Aperçu réservé aux PDF.");
        return FileResponse.of(version,service.read(version),true);
    }
}
