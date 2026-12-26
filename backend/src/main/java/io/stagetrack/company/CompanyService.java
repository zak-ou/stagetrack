package io.stagetrack.company;

import com.fasterxml.jackson.databind.node.ObjectNode;
import io.stagetrack.common.domain.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompanyService {
    private final CompanyRepository repo;
    private final Inputs inputs;

    CompanyService(CompanyRepository repo, Inputs inputs) {
        this.repo = repo;
        this.inputs = inputs;
    }

    Page<Company> list(UUID owner, Map<String,String> query) {
        return repo.list(owner, query);
    }

    Company get(UUID owner, UUID id) {
        return repo.get(owner, id);
    }

    @Transactional
    public Company create(UUID owner, ObjectNode body) {
        var input = inputs.read(CompanyInput.class, null, body);
        validate(owner, input);
        var created = repo.create(owner, input);
        return created;
    }

    @Transactional
    public Company update(UUID owner, UUID id, ObjectNode body) {
        var current = repo.lock(owner, id);
        var input = inputs.read(CompanyInput.class, current, body);
        validate(owner, input);
        return repo.update(owner, id, input);
    }

    private void validate(UUID owner, CompanyInput input) {
        Inputs.url(input.website());
        Inputs.url(input.logoUrl());
    }

    void archive(UUID owner, UUID id, boolean archived) {
        repo.setArchived(owner, id, archived);
    }
}
