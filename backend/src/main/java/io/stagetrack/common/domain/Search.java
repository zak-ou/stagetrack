package io.stagetrack.common.domain;

import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;

// All column expressions come from repositories. Request values are bound separately.
final class Search {
    private static final Map<String, Class<? extends Enum<?>>> ENUM_FILTERS = Map.of(
        "priority", io.stagetrack.application.Priority.class,
        "status", io.stagetrack.application.ApplicationStatus.class,
        "employmentType", io.stagetrack.joboffer.EmploymentType.class,
        "workMode", io.stagetrack.joboffer.WorkMode.class);

    private final JdbcClient db;
    private final Map<String,String> query;
    private final Map<String,Object> args = new HashMap<>();

    Search(JdbcClient db, UUID owner, Map<String,String> query) {
        this.db = db;
        this.query = query;
        args.put("owner", owner);
    }

    private int number(String key, int fallback, int min, int max) {
        try {
            int value = Integer.parseInt(query.getOrDefault(key, String.valueOf(fallback)));
            if (value >= min && value <= max) return value;
        } catch (NumberFormatException ignored) {}
        throw Inputs.bad("Pagination invalide.");
    }

    <T> Page<T> fetch(Class<T> type, String select, String from, String text,
                      Map<String,String> sorts, Map<String,String> filters, boolean archives) {
        int page = number("page", 0, 0, 1000000);
        int size = number("size", 20, 1, 100);
        String sort = sorts.get(query.getOrDefault("sort", "createdAt"));
        String direction = query.getOrDefault("direction","desc").toLowerCase(Locale.ROOT);
        if (sort == null || !Set.of("asc","desc").contains(direction)) throw Inputs.bad("Tri invalide.");
        String where = from + " WHERE r.user_id=:owner";
        if (archives) {
            where += switch (query.getOrDefault("archived","false")) {
                case "true" -> " AND r.archived_at IS NOT NULL";
                case "false" -> " AND r.archived_at IS NULL";
                case "all" -> "";
                default -> throw Inputs.bad("Filtre d’archive invalide.");
            };
        }
        String term = query.getOrDefault("q","").strip();
        if (term.length() > 200) throw Inputs.bad("Recherche trop longue.");
        if (!term.isEmpty()) {
            where += " AND lower(concat_ws(' ', " + text + ")) LIKE lower(:q) ESCAPE '!'";
            args.put("q", "%" + term.replace("!","!!").replace("%","!%").replace("_","!_") + "%");
        }
        for (var filter : filters.entrySet()) {
            String key = filter.getKey();
            String value = query.get(key);
            if (value == null || value.isBlank()) continue;
            if (ENUM_FILTERS.containsKey(key) && Arrays.stream(ENUM_FILTERS.get(key).getEnumConstants())
                    .noneMatch(option -> option.name().equals(value))) throw Inputs.bad("Filtre invalide.");
            where += " AND " + filter.getValue() + "=:" + key;
            try {
                args.put(key, key.endsWith("Id") ? UUID.fromString(value) : value);
            } catch (IllegalArgumentException e) {
                throw Inputs.bad("Identifiant invalide.");
            }
        }
        long total = db.sql("SELECT count(*)" + where).params(args).query(Long.class).single();
        var rows = db.sql(select + where + " ORDER BY " + sort + " " + direction +
                " NULLS LAST, r.id LIMIT :size OFFSET :offset")
            .params(args).param("size",size).param("offset",page*size).query(type).list();
        return new Page<>(rows,total,page,size);
    }
}
