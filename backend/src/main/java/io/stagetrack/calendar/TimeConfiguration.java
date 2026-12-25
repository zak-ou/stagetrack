package io.stagetrack.calendar;

import java.time.Clock;
import org.springframework.context.annotation.*;

@Configuration
class TimeConfiguration {
    @Bean Clock clock() { return Clock.systemUTC(); }
}
