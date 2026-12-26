package io.stagetrack.joboffer;

import com.fasterxml.jackson.databind.node.ObjectNode;
import io.stagetrack.common.domain.*;
import io.stagetrack.company.CompanyRepository;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobOfferService {
    private final JobOfferRepository repo;
    private final Inputs inputs;
    private final CompanyRepository companies;

    JobOfferService(JobOfferRepository repo, Inputs inputs, CompanyRepository companies) {
        this.repo = repo;
        this.inputs = inputs;
        this.companies = companies;
    }

    Page<JobOffer> list(UUID owner, Map<String,String> query) {
        return repo.list(owner, query);
    }

    JobOffer get(UUID owner, UUID id) {
        return repo.get(owner, id);
    }

    @Transactional
    public JobOffer create(UUID owner, ObjectNode body) {
        var input = inputs.read(JobOfferInput.class, null, body);
        validate(owner, input);
        var created = repo.create(owner, input);
        return created;
    }

    @Transactional
    public JobOffer update(UUID owner, UUID id, ObjectNode body) {
        var current = repo.lock(owner, id);
        var input = inputs.read(JobOfferInput.class, current, body);
        validate(owner, input);
        return repo.update(owner, id, input);
    }

    private void validate(UUID owner, JobOfferInput input) {
        Inputs.url(input.sourceUrl());
        if (input.deadline() != null && input.publishedAt() != null && input.deadline().isBefore(input.publishedAt()))
            throw Inputs.bad("La date limite précède la publication.");
        companies.get(owner, input.companyId());
    }

    void archive(UUID owner, UUID id, boolean archived) {
        repo.setArchived(owner, id, archived);
    }
}
