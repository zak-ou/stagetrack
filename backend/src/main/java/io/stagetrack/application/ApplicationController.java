package io.stagetrack.application;

import com.fasterxml.jackson.databind.node.ObjectNode;
import io.stagetrack.common.domain.Page;
import java.security.Principal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/applications")
class ApplicationController {
    private final ApplicationService service;

    ApplicationController(ApplicationService service) {
        this.service = service;
    }

    @GetMapping(params="view=board")
    Page<BoardCard> board(Principal principal, @RequestParam Map<String,String> query) {
        return service.board(UUID.fromString(principal.getName()), query);
    }

    @GetMapping
    Page<Application> list(Principal principal, @RequestParam Map<String,String> query) {
        return service.list(UUID.fromString(principal.getName()), query);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Application create(Principal principal, @RequestBody ObjectNode body) {
        return service.create(UUID.fromString(principal.getName()), body);
    }

    @GetMapping("/{id}")
    Application get(Principal principal, @PathVariable UUID id) {
        return service.get(UUID.fromString(principal.getName()), id);
    }

    @PostMapping("/{id}/restore")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void restore(Principal principal, @PathVariable UUID id) {
        service.archive(UUID.fromString(principal.getName()), id, false);
    }

    @PatchMapping("/{id}")
    Application update(Principal principal, @PathVariable UUID id, @RequestBody ObjectNode body) {
        return service.update(UUID.fromString(principal.getName()), id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(Principal principal, @PathVariable UUID id) {
        service.archive(UUID.fromString(principal.getName()), id, true);
    }
}
