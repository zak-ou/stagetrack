package io.stagetrack.dashboard;

import java.security.Principal;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.*;
import io.stagetrack.dashboard.DashboardRepository.*;

@RestController
@RequestMapping("/api/v1/dashboard")
class DashboardController {
    private final DashboardRepository stats;

    DashboardController(DashboardRepository stats) {
        this.stats = stats;
    }

    private DateRange period(Map<String,String> params) {
        return DateRange.parse(params,LocalDate.now(ZoneOffset.UTC));
    }

    private Map<String,Long> byLabel(List<Count> rows) {
        return rows.stream().collect(Collectors.toMap(Count::label,Count::total));
    }

    @GetMapping("/summary")
    Summary summary(Principal user, @RequestParam Map<String,String> params) {
        return Summary.calculate(byLabel(statuses(user,params)));
    }

    @GetMapping("/status-distribution")
    List<Count> statuses(Principal user, @RequestParam Map<String,String> params) {
        return stats.statuses(UUID.fromString(user.getName()),period(params));
    }

    @GetMapping("/application-trends")
    List<Trend> trends(Principal user, @RequestParam Map<String,String> params) {
        return stats.trends(UUID.fromString(user.getName()),period(params));
    }

    @GetMapping("/employment-types")
    List<Count> contracts(Principal user, @RequestParam Map<String,String> params) {
        return stats.contracts(UUID.fromString(user.getName()),period(params));
    }

    @GetMapping("/top-companies")
    List<Count> companies(Principal user, @RequestParam Map<String,String> params) {
        return stats.companies(UUID.fromString(user.getName()),period(params));
    }

    @GetMapping("/conversion-funnel")
    List<Count> funnel(Principal user, @RequestParam Map<String,String> params) {
        var counts = byLabel(stats.funnel(UUID.fromString(user.getName()),period(params)));
        return List.of("APPLIED","IN_REVIEW","INTERVIEW","OFFER_RECEIVED","ACCEPTED").stream()
            .map(stage -> new Count(stage, counts.getOrDefault(stage,0L))).toList();
    }

    @GetMapping("/recent-activity")
    List<Activity> activity(Principal user, @RequestParam Map<String,String> params) {
        return stats.activity(UUID.fromString(user.getName()),period(params));
    }
}
