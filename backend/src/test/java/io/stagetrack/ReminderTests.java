package io.stagetrack;

import io.stagetrack.calendar.*;
import io.stagetrack.notification.NotificationSender;
import io.stagetrack.reminder.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;

class ReminderTests extends DomainFixture {
    @Autowired JdbcClient db;
    @Autowired TransactionTemplate tx;
    @Autowired EventRepository events;
    @Autowired List<NotificationSender> channels;
    static final Instant NOW = Instant.parse("2032-04-20T09:00:00Z");

    ReminderProcessor engine(Instant now, List<NotificationSender> senders) {
        return new ReminderProcessor(db,Clock.fixed(now,ZoneOffset.UTC),tx,events,senders);
    }

    String event() throws Exception {
        return create("events", Map.of("type","FOLLOW_UP","title","Relance","startAt",NOW.plusSeconds(3600),
            "endAt",NOW.plusSeconds(4200)));
    }

    String remind(String event, String channel) throws Exception {
        return create("events/"+event+"/reminders", Map.of("channel",channel,"remindAt",NOW));
    }

    String state(String id) {
        return db.sql("SELECT status FROM stagetrack.reminders WHERE id=?").param(UUID.fromString(id))
            .query(String.class).single();
    }

    @Test
    void linkedInterviewTimezoneReschedulingAndCancellation() throws Exception {
        String application = create("applications",Map.of("companyId",company,"title","Design","status","APPLIED"));
        String id = create("events",Map.of("type","INTERVIEW","title","Entretien","applicationId",application,
            "interviewType","HR","mode","VIDEO","startAt","2032-04-20T12:00:00+02:00","endAt","2032-04-20T13:00:00+02:00",
            "reminders", List.of(Map.of("channel","IN_APP","remindAt",NOW))));
        String path = "events/"+id;
        assertThat(get(path).get("startAt").asText()).isEqualTo("2032-04-20T10:00:00Z");
        assertThat(get("applications/"+application).get("status").asText()).isEqualTo("APPLIED");
        assertThat(get("events?from=2032-04-20T10:10:00Z&to=2032-04-20T12:00:00Z&type=INTERVIEW&size=1")
            .get("total").asInt()).isOne();
        call("PATCH",path,Map.of("endAt",NOW),400);
        call("PATCH",path,Map.of("startAt",NOW.plusSeconds(7200),"endAt",NOW.plusSeconds(8100)),200);
        var row = get(path+"/reminders").at("/items/0");
        assertThat(row.get("remindAt").asText()).isEqualTo("2032-04-20T10:00:00Z");
        String second = remind(id,"IN_APP");
        call("PATCH",path+"/status",Map.of("status","CANCELLED"),200);
        assertThat(state(second)).isEqualTo("CANCELLED");
        assertThat(state(row.get("id").asText())).isEqualTo("CANCELLED");
        call("DELETE",path,null,204);
        call("GET",path,null,404);
    }

    @Test
    void concurrentDeliveryAndReadPermissions() throws Exception {
        String event = event();
        String id = remind(event,"IN_APP");
        engine(NOW.minusSeconds(1),channels).processDue();
        assertThat(state(id)).isEqualTo("PENDING");
        var engine = engine(NOW,channels);
        try (var pool = Executors.newFixedThreadPool(4)) {
            var gate = new CountDownLatch(1);
            var tasks = new ArrayList<Future<?>>();
            for (int i=0;i<4;i++) tasks.add(pool.submit(() -> { gate.await(); engine.processDue(); return null; }));
            gate.countDown();
            for (var task:tasks) task.get(10,TimeUnit.SECONDS);
        }
        engine.processDue();
        assertThat(state(id)).isEqualTo("SENT");
        assertThat(get("notifications/unread-count").get("count").asInt()).isOne();
        var notes = get("notifications?status=UNREAD&type=FOLLOW_UP_REMINDER");
        assertThat(notes.get("total").asInt()).isOne();
        String note = "notifications/"+notes.at("/items/0/id").asText();
        String original = bearer;
        login();
        assertThat(get("notifications").get("total").asInt()).isZero();
        call("PATCH",note+"/read",null,404);
        call("DELETE",note,null,404);
        call("GET","events/"+event,null,404);
        call("POST","events/"+event+"/reminders",Map.of("channel","IN_APP","remindAt",NOW),404);
        call("DELETE","reminders/"+id,null,404);
        bearer = original;
        call("PATCH",note+"/read",null,204);
        assertThat(get("notifications/unread-count").get("count").asInt()).isZero();
        call("DELETE",note,null,204);
        engine.processDue();
        assertThat(get("notifications").get("total").asInt()).isZero();
    }

    @Test
    void expiredReservationRecoveredByNewWorker() throws Exception {
        String id = remind(event(),"IN_APP");
        db.sql("UPDATE stagetrack.reminders SET status='PROCESSING',lease_id=?,lease_until=? WHERE id=?")
            .params(UUID.randomUUID(),NOW.plusSeconds(60).atOffset(ZoneOffset.UTC),UUID.fromString(id)).update();
        engine(NOW,channels).processDue();
        assertThat(state(id)).isEqualTo("PROCESSING");
        engine(NOW.plusSeconds(61),channels).processDue();
        assertThat(state(id)).isEqualTo("SENT");
        call("PATCH","notifications/read-all",null,204);
        assertThat(get("notifications/unread-count").get("count").asInt()).isZero();
    }

    @Test
    void optInRetryLimitsAndOptOut() throws Exception {
        String event = event();
        call("POST","events/"+event+"/reminders",Map.of("channel","EMAIL","remindAt",NOW),400);
        call("PATCH","notifications/preferences",Map.of("emailEnabled",true),200);
        String id = remind(event,"EMAIL");
        AtomicInteger attempts = new AtomicInteger();
        NotificationSender broken = new NotificationSender() {
            public Reminder.Channel channel() { return Reminder.Channel.EMAIL; }
            public void send(Reminder r, CalendarEvent e, String email, Instant now) {
                attempts.incrementAndGet();
                throw new IllegalStateException("SMTP unavailable");
            }
        };
        for (long elapsed : new long[]{0,1,60,180,500}) {
            engine(NOW.plusSeconds(elapsed),List.of(broken)).processDue();
        }
        assertThat(attempts).hasValue(3);
        assertThat(state(id)).isEqualTo("FAILED");
        assertThat(get("reminders?status=FAILED").at("/items/0/retryCount").asInt()).isEqualTo(3);
        String pending = remind(event(),"EMAIL");
        call("PATCH","notifications/preferences",Map.of("emailEnabled",false),200);
        assertThat(state(pending)).isEqualTo("CANCELLED");
    }

    @Test
    void followUpEditsDeadlinesAndForeignAssociations() throws Exception {
        String offer = offer();
        call("PATCH","job-offers/"+offer, Map.of("deadline","2032-04-21"),200);
        assertThat(get("events/deadlines?from=2032-04-20&to=2032-04-22").at("/items/0/id").asText()).isEqualTo(offer);
        String app = create("applications",Map.of("title","Design","companyId",company));
        String event = event();
        String reminder = remind(event,"IN_APP");
        call("PATCH","reminders/"+reminder,Map.of("remindAt",NOW.plusSeconds(60)),200);
        call("DELETE","reminders/"+reminder,null,204);
        assertThat(state(reminder)).isEqualTo("CANCELLED");
        call("PATCH","events/"+event+"/status",Map.of("status","COMPLETED"),200);
        assertThat(get("events?type=FOLLOW_UP&status=COMPLETED").get("total").asInt()).isOne();
        login();
        for (String key : List.of("applicationId","jobOfferId")) {
            call("POST","events",Map.of("title","Test","type","FOLLOW_UP","startAt",NOW,
                "endAt",NOW.plusSeconds(300),key,key.equals("applicationId") ? app : offer),404);
        }
        assertThat(get("events/deadlines").get("total").asInt()).isZero();
    }
}
