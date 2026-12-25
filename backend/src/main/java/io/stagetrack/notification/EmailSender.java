package io.stagetrack.notification;

import io.stagetrack.calendar.CalendarEvent;
import io.stagetrack.reminder.Reminder;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
class EmailSender implements NotificationSender {
    private final JavaMailSender mail;
    private final String from;

    EmailSender(JavaMailSender mail, @Value("${MAIL_FROM:noreply@stagetrack.local}") String from) {
        this.mail = mail;
        this.from = from;
    }

    public Reminder.Channel channel() { return Reminder.Channel.EMAIL; }

    public void send(Reminder reminder, CalendarEvent event, String accountEmail, Instant now) {
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(accountEmail);
        message.setSubject("StageTrack · Rappel personnel");
        message.setText("Votre événement « "+event.title()+" » est prévu le "+event.startAt()+
            " (UTC). Retrouvez les détails et votre heure locale dans le calendrier StageTrack.");
        mail.send(message);
    }
}
