package io.stagetrack.contact;

import com.fasterxml.jackson.databind.node.ObjectNode;
import io.stagetrack.common.domain.*;
import io.stagetrack.company.CompanyRepository;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ContactService {
    private final ContactRepository repo;
    private final Inputs inputs;
    private final CompanyRepository companies;

    ContactService(ContactRepository repo, Inputs inputs, CompanyRepository companies) {
        this.repo = repo;
        this.inputs = inputs;
        this.companies = companies;
    }

    Page<Contact> list(UUID owner, UUID companyId, Map<String,String> query) {
        companies.get(owner, companyId);
        query = new HashMap<>(query);
        query.put("companyId", companyId.toString());
        return repo.list(owner, query);
    }

    Contact get(UUID owner, UUID id) {
        return repo.get(owner, id);
    }

    @Transactional
    public Contact create(UUID owner, UUID companyId, ObjectNode body) {
        companies.get(owner, companyId);
        var input = inputs.read(ContactInput.class, null, body);
        validate(owner, input);
        var created = repo.create(owner, companyId, input);
        return created;
    }

    @Transactional
    public Contact update(UUID owner, UUID id, ObjectNode body) {
        var current = repo.lock(owner, id);
        var input = inputs.read(ContactInput.class, current, body);
        validate(owner, input);
        return repo.update(owner, id, input);
    }

    private void validate(UUID owner, ContactInput input) {
        Inputs.url(input.linkedInUrl());
    }

    void delete(UUID owner, UUID id) {
        repo.delete(owner, id);
    }
}
