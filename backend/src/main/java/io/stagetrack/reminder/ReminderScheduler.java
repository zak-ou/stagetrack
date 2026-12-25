package io.stagetrack.reminder;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.*;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name="reminders.enabled",matchIfMissing=true)
class ReminderScheduler {
    private final ReminderProcessor processor;

    ReminderScheduler(ReminderProcessor processor) { this.processor = processor; }

    @Scheduled(fixedDelayString="${reminders.delay-ms:15000}")
    void run() { processor.processDue(); }
}
