package io.stagetrack.calendar;

import com.fasterxml.jackson.databind.node.ObjectNode;
import io.stagetrack.application.ApplicationRepository;
import io.stagetrack.common.domain.Inputs;
import io.stagetrack.joboffer.JobOfferRepository;
import io.stagetrack.reminder.ReminderService;
import java.time.Duration;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class EventService {
    private final EventRepository events;
    private final ApplicationRepository applications;
    private final JobOfferRepository offers;
    private final ReminderService reminders;
    private final Inputs inputs;

    EventService(EventRepository events, ApplicationRepository applications, JobOfferRepository offers,
                 ReminderService reminders, Inputs inputs) {
        this.events = events;
        this.applications = applications;
        this.offers = offers;
        this.reminders = reminders;
        this.inputs = inputs;
    }

    @Transactional
    public CalendarEvent save(UUID owner, UUID id, ObjectNode body) {
        var previous = id == null ? null : events.get(owner,id,true);
        var additions = body.remove("reminders");
        var input = inputs.read(EventInput.class,previous,body);
        input.check();
        var application = input.applicationId()==null ? null : applications.get(owner,input.applicationId());
        if (input.jobOfferId()!=null) {
            var offer = offers.get(owner,input.jobOfferId());
            if (application!=null && (!offer.companyId().equals(application.companyId()) ||
                application.jobOfferId()!=null && !offer.id().equals(application.jobOfferId())))
                throw Inputs.bad("Offre incompatible avec la candidature.");
        }
        var event = events.save(owner,id==null ? UUID.randomUUID() : id,input,previous==null);
        if (previous!=null) reminders.shift(owner,id,Duration.between(previous.startAt(),event.startAt()));
        if (additions!=null) {
            if (!additions.isArray() || additions.size()>20) throw Inputs.bad("Liste de rappels invalide.");
            for (var node : additions) {
                if (!(node instanceof ObjectNode value)) throw Inputs.bad("Rappel invalide.");
                reminders.create(owner,event.id(),value);
            }
        }
        return event;
    }

    @Transactional
    public void status(UUID owner, UUID id, CalendarEvent.Status status, boolean delete) {
        events.get(owner,id,true);
        events.status(owner,id,status,delete);
        if (status!=CalendarEvent.Status.SCHEDULED) reminders.cancelForEvent(owner,id);
    }
}
