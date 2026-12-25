package io.stagetrack.dashboard;

import io.stagetrack.common.domain.Inputs;
import java.time.*;
import java.util.Map;

record DateRange(LocalDate start, LocalDate end) {
    static DateRange parse(Map<String,String> params, LocalDate today) {
        var period = params.getOrDefault("period", "all");
        return switch (period) {
            case "all" -> new DateRange(null, null);
            case "7", "30", "90" -> new DateRange(today.minusDays(Integer.parseInt(period)-1), today);
            case "custom" -> {
                try {
                    var from = LocalDate.parse(params.getOrDefault("from",""));
                    var to = LocalDate.parse(params.getOrDefault("to",""));
                    if (from.isAfter(to) || from.getYear() < 1 || to.getYear() > 9999)
                        throw Inputs.bad("Intervalle invalide.");
                    yield new DateRange(from, to);
                } catch (DateTimeException ex) {
                    throw Inputs.bad("Deux dates au format AAAA-MM-JJ sont requises.");
                }
            }
            default -> throw Inputs.bad("Période inconnue.");
        };
    }

    String predicate(String column) {
        return start == null ? "" : " AND " + column + " >= :start AND " + column + " < :end";
    }
}
