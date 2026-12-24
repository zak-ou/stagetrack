package io.stagetrack.contact;

import com.fasterxml.jackson.databind.node.ObjectNode;
import io.stagetrack.common.domain.Page;
import java.security.Principal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
class ContactController {
    private final ContactService service;

    ContactController(ContactService service) {
        this.service = service;
    }

    @GetMapping("/companies/{companyId}/contacts")
    Page<Contact> list(Principal principal, @PathVariable UUID companyId, @RequestParam Map<String,String> query) {
        return service.list(UUID.fromString(principal.getName()), companyId, query);
    }

    @PostMapping("/companies/{companyId}/contacts")
    @ResponseStatus(HttpStatus.CREATED)
    Contact create(Principal principal, @PathVariable UUID companyId, @RequestBody ObjectNode body) {
        return service.create(UUID.fromString(principal.getName()), companyId, body);
    }

    @PatchMapping("/contacts/{id}")
    Contact update(Principal principal, @PathVariable UUID id, @RequestBody ObjectNode body) {
        return service.update(UUID.fromString(principal.getName()), id, body);
    }

    @DeleteMapping("/contacts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(Principal principal, @PathVariable UUID id) {
        service.delete(UUID.fromString(principal.getName()), id);
    }
}
