package io.stagetrack.common.domain;

import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;

public abstract class OwnedRepository<T> {
    protected final JdbcClient db;
    private final Class<T> type;
    private final String table;
    private final String from;
    private final String select;

    protected OwnedRepository(JdbcClient db, Class<T> type, String table, boolean companyName) {
        this(db, type, table, companyName, "", "");
    }

    protected OwnedRepository(JdbcClient db, Class<T> type, String table, boolean companyName,
                              String extraFields, String extraJoins) {
        this.db = db;
        this.type = type;
        this.table = "stagetrack." + table;
        this.from = " FROM " + this.table + " r" + (companyName
            ? " JOIN stagetrack.companies c ON c.id=r.company_id AND c.user_id=r.user_id" : "") + extraJoins;
        this.select = "SELECT r.*" + (companyName ? ", c.name AS company_name" : "") + extraFields;
    }

    public T get(UUID owner, UUID id) {
        return db.sql(select + from + " WHERE r.user_id=? AND r.id=?")
            .params(owner, id).query(type).optional().orElseThrow(Inputs::missing);
    }

    public T lock(UUID owner, UUID id) {
        db.sql("SELECT id FROM " + table + " WHERE user_id=? AND id=? FOR UPDATE")
            .params(owner, id).query(UUID.class).optional().orElseThrow(Inputs::missing);
        return get(owner, id);
    }

    protected Page<T> search(UUID owner, Map<String,String> params, String text,
                              Map<String,String> sorts, Map<String,String> filters, boolean archives) {
        return new Search(db, owner, params).fetch(type, select, from, text, sorts, filters, archives);
    }

    protected <R> Page<R> project(UUID owner, Map<String,String> params, Class<R> result, String columns,
                                  String text, Map<String,String> sorts, Map<String,String> filters) {
        return new Search(db, owner, params).fetch(result, "SELECT " + columns, from, text, sorts, filters, true);
    }

    protected void archive(UUID owner, UUID id, boolean archived) {
        String value = archived ? "COALESCE(archived_at,CURRENT_TIMESTAMP)" : "NULL";
        if (db.sql("UPDATE " + table + " SET updated_at=CURRENT_TIMESTAMP, archived_at=" + value
                + " WHERE user_id=? AND id=?").params(owner,id).update() == 0) throw Inputs.missing();
    }

    protected static String code(Enum<?> value) {
        return value == null ? null : value.name();
    }
}
