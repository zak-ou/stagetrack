package io.stagetrack.dashboard;

import java.util.Map;

record Summary(long total, long active, long sent, long pending, long interviews, long offers,
               long accepted, long rejected, double responseRate, double acceptanceRate) {
    static Summary calculate(Map<String,Long> counts) {
        long sent = counts.getOrDefault("APPLIED",0L);
        long review = counts.getOrDefault("IN_REVIEW",0L);
        long interviews = counts.getOrDefault("INTERVIEW",0L);
        long offers = counts.getOrDefault("OFFER_RECEIVED",0L);
        long accepted = counts.getOrDefault("ACCEPTED",0L);
        long rejected = counts.getOrDefault("REJECTED",0L);
        long replies = review + interviews + offers + accepted + rejected;
        long active = counts.getOrDefault("DRAFT",0L) + sent + review + interviews + offers;
        return new Summary(counts.values().stream().mapToLong(Long::longValue).sum(), active,
            sent, sent + review, interviews, offers, accepted, rejected,
            percent(replies, replies + sent), percent(accepted, accepted + rejected));
    }

    static double percent(long value, long total) {
        return total == 0 ? 0 : Math.round(1000.0 * value / total) / 10.0;
    }
}
