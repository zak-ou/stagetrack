package io.stagetrack.dashboard;

import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class DashboardRepository {
    record Count(String label, long total) {}
    record Trend(LocalDate week, long total) {}

    private final JdbcClient db;

    DashboardRepository(JdbcClient db) {
        this.db = db;
    }

    private JdbcClient.StatementSpec query(String sql, UUID owner, DateRange range) {
        var statement = db.sql(sql).param("owner",owner);
        if (range.start() != null) {
            statement.param("start",range.start().atStartOfDay().atOffset(ZoneOffset.UTC))
                .param("end",range.end().plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC));
        }
        return statement;
    }

    private String scope(DateRange range) {
        return " WHERE a.user_id=:owner AND a.archived_at IS NULL" + range.predicate("a.created_at");
    }

    List<Count> statuses(UUID owner, DateRange range) {
        return query("SELECT a.status AS label, count(*) AS total FROM stagetrack.applications a"
            + scope(range) + " GROUP BY a.status ORDER BY a.status",owner,range).query(Count.class).list();
    }

    List<Trend> trends(UUID owner, DateRange range) {
        return query("""
            SELECT CAST(a.created_at AT TIME ZONE 'UTC' AS date)
                     - (CAST(EXTRACT(ISODOW FROM a.created_at AT TIME ZONE 'UTC') AS integer) - 1) AS week_start,
                   count(*) AS total FROM stagetrack.applications a
            """ + scope(range) + " GROUP BY 1 ORDER BY 1",owner,range)
            .query((rs,i) -> new Trend(rs.getObject(1,LocalDate.class),rs.getLong(2))).list();
    }

    List<Count> contracts(UUID owner, DateRange range) {
        return query("""
            SELECT coalesce(o.employment_type, 'SPONTANEOUS') AS label, count(*) AS total
            FROM stagetrack.applications a
            LEFT JOIN stagetrack.job_offers o ON o.id=a.job_offer_id AND o.user_id=a.user_id
            """ + scope(range) + " GROUP BY 1 ORDER BY 2 DESC, 1",owner,range).query(Count.class).list();
    }

    List<Count> companies(UUID owner, DateRange range) {
        return query("""
            SELECT c.name AS label, count(*) AS total FROM stagetrack.applications a
            JOIN stagetrack.companies c ON c.id=a.company_id AND c.user_id=a.user_id
            """ + scope(range) + """
             AND a.status <> 'DRAFT' AND (a.status <> 'WITHDRAWN' OR a.applied_at IS NOT NULL)
            GROUP BY c.id, c.name ORDER BY total DESC, c.name, c.id LIMIT 5
            """,owner,range).query(Count.class).list();
    }

    List<Count> funnel(UUID owner, DateRange range) {
        // A correction replaces the preceding event for analytics only.
        return query("""
            SELECT stage AS label, count(DISTINCT application_id) AS total FROM (
                SELECT h.application_id, h.new_status AS stage,
                       lead(h.correction) OVER (PARTITION BY h.application_id ORDER BY h.sequence_number) AS corrected
                FROM stagetrack.application_status_history h
                JOIN stagetrack.applications a ON a.id=h.application_id
            """ + scope(range) + """
            ) events WHERE corrected IS NOT TRUE GROUP BY stage
            """,owner,range).query(Count.class).list();
    }

    record Activity(String kind, UUID id, String title, Instant occurredAt,
                    String previousStatus, String newStatus, boolean correction) {}

    List<Activity> activity(UUID owner, DateRange range) {
        String sql = """
            SELECT 'STATUS' AS kind, a.id, a.title, h.changed_at AS occurred_at,
                   h.previous_status, h.new_status, h.correction
            FROM stagetrack.application_status_history h
            JOIN stagetrack.applications a ON a.id=h.application_id
            WHERE a.user_id=:owner AND h.previous_status IS NOT NULL
            """ + range.predicate("h.changed_at") + """
             UNION ALL
            SELECT 'APPLICATION', a.id, a.title, a.created_at, NULL, NULL, false
            FROM stagetrack.applications a WHERE a.user_id=:owner
            """ + range.predicate("a.created_at") + """
             UNION ALL
            SELECT 'COMPANY', c.id, c.name, c.created_at, NULL, NULL, false
            FROM stagetrack.companies c WHERE c.user_id=:owner
            """ + range.predicate("c.created_at") + """
             UNION ALL
            SELECT 'OFFER', o.id, o.title, o.created_at, NULL, NULL, false
            FROM stagetrack.job_offers o WHERE o.user_id=:owner
            """ + range.predicate("o.created_at") + " ORDER BY occurred_at DESC, id LIMIT 12";
        return query(sql,owner,range).query(Activity.class).list();
    }
}
