package io.stagetrack.common.domain;

import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;

/** SQL fragments are supplied only by repositories. Parameters are bound separately. */
public final class AgendaQuery {
    private final JdbcClient db;
    private final Map<String,String> params;
    private final Map<String,Object> values = new HashMap<>();
    private String from;

    public AgendaQuery(JdbcClient db, UUID owner, Map<String,String> params, String source) {
        this.db = db;
        this.params = params;
        this.from = " FROM " + source + " WHERE r.user_id=:owner";
        values.put("owner",owner);
    }

    public AgendaQuery where(String condition) {
        from += " AND " + condition;
        return this;
    }

    public AgendaQuery bind(String condition, String key, Object value) {
        values.put(key,value);
        return where(condition);
    }

    public AgendaQuery filter(String key, String column, Class<? extends Enum<?>> type) {
        String value = params.get(key);
        if (value == null || value.isBlank()) return this;
        if (Arrays.stream(type.getEnumConstants()).noneMatch(v -> v.name().equals(value)))
            throw Inputs.bad("Filtre invalide.");
        String parameter = "filter" + key;
        return bind(column+"=:"+parameter,parameter,value);
    }

    public AgendaQuery period(String start, String end) {
        try {
            Instant after = params.containsKey("from") ? Instant.parse(params.get("from")) : null;
            Instant before = params.containsKey("to") ? Instant.parse(params.get("to")) : null;
            if (after != null && before != null && !after.isBefore(before)) throw Inputs.bad("Période invalide.");
            if (after != null) bind(end+(end.equals(start) ? ">=:afterDate" : ">:afterDate"),"afterDate",after.atOffset(ZoneOffset.UTC));
            if (before != null) bind(start+"<:beforeDate","beforeDate",before.atOffset(ZoneOffset.UTC));
        } catch (DateTimeException e) {
            throw Inputs.bad("Date ISO avec fuseau requise.");
        }
        return this;
    }

    public <T> Page<T> page(Class<T> type, String columns, String order) {
        int page, size;
        try {
            page = Integer.parseInt(params.getOrDefault("page","0"));
            size = Integer.parseInt(params.getOrDefault("size","20"));
        } catch (NumberFormatException e) { throw Inputs.bad("Pagination invalide."); }
        if (page < 0 || page > 1000000 || size < 1 || size > 100) throw Inputs.bad("Pagination invalide.");
        long count = db.sql("SELECT count(*)"+from).params(values).query(Long.class).single();
        var items = db.sql("SELECT "+columns+from+" ORDER BY "+order+",r.id LIMIT :size OFFSET :offset")
            .params(values).param("size",size).param("offset",page*size).query(type).list();
        return new Page<>(items,count,page,size);
    }
}
