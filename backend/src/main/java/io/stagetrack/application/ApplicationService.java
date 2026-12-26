package io.stagetrack.application;

import com.fasterxml.jackson.databind.node.ObjectNode;
import io.stagetrack.common.domain.*;
import io.stagetrack.company.CompanyRepository;
import io.stagetrack.joboffer.JobOfferRepository;
import io.stagetrack.contact.ContactRepository;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationService {
    private final ApplicationRepository repo;
    private final Inputs inputs;
    private final CompanyRepository companies;
    private final JobOfferRepository offers;
    private final ContactRepository contacts;
    private final StatusHistory history;

    ApplicationService(ApplicationRepository repo, Inputs inputs, CompanyRepository companies, JobOfferRepository offers, ContactRepository contacts, StatusHistory history) {
        this.repo = repo;
        this.inputs = inputs;
        this.companies = companies;
        this.offers = offers;
        this.contacts = contacts;
        this.history = history;
    }

    Page<BoardCard> board(UUID owner, Map<String,String> query) {
        var params = new HashMap<>(query);
        params.put("archived", "false");
        return repo.board(owner, params);
    }

    Page<Application> list(UUID owner, Map<String,String> query) {
        return repo.list(owner, query);
    }

    Application get(UUID owner, UUID id) {
        return repo.get(owner, id);
    }

    @Transactional
    public Application create(UUID owner, ObjectNode body) {
        var input = inputs.read(ApplicationInput.class, null, body);
        validate(owner, input);
        var created = repo.create(owner, input);
        history.record(created, null, null, false);
        return created;
    }

    @Transactional
    public Application update(UUID owner, UUID id, ObjectNode body) {
        if (body.has("status")) throw Inputs.bad("Utilisez la route de changement de statut.");
        var current = repo.lock(owner, id);
        var input = inputs.read(ApplicationInput.class, current, body);
        validate(owner, input);
        return repo.update(owner, id, input);
    }

    private void validate(UUID owner, ApplicationInput input) {
        companies.get(owner, input.companyId());
        if (input.jobOfferId() != null && !offers.get(owner, input.jobOfferId()).companyId().equals(input.companyId()))
            throw Inputs.bad("L’offre ne correspond pas à cette entreprise.");
        if (input.contactId() != null && !contacts.get(owner, input.contactId()).companyId().equals(input.companyId()))
            throw Inputs.bad("Le contact ne correspond pas à cette entreprise.");
    }

    void archive(UUID owner, UUID id, boolean archived) {
        repo.setArchived(owner, id, archived);
    }
}
