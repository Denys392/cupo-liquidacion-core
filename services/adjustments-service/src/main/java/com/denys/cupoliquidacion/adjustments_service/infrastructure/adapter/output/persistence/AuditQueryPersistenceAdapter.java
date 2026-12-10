package com.denys.cupoliquidacion.adjustments_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.adjustments_service.application.port.output.AuditQueryPort;
import com.denys.cupoliquidacion.adjustments_service.domain.model.AuditFilter;
import com.denys.cupoliquidacion.adjustments_service.domain.model.AuditPage;
import com.denys.cupoliquidacion.adjustments_service.domain.model.AuditRecord;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class AuditQueryPersistenceAdapter implements AuditQueryPort {
    private final JdbcClient jdbc;
    public AuditQueryPersistenceAdapter(JdbcClient jdbc) { this.jdbc = jdbc; }

    private static final String COLS = """
        audit_id, correlation_id, actor_id, actor_type, username, role_snapshot, service_name,
        action, entity_type, entity_id, before_state, after_state, reason, result, occurred_at, source""";

    private String where(AuditFilter f, Map<String, Object> p) {
        var w = new StringBuilder(" WHERE 1=1");
        if (f.from() != null)          { w.append(" AND occurred_at >= :from");          p.put("from", f.from().atOffset(ZoneOffset.UTC)); }
        if (f.to() != null)            { w.append(" AND occurred_at < :to");             p.put("to", f.to().atOffset(ZoneOffset.UTC)); }
        if (f.action() != null)        { w.append(" AND action = :action");              p.put("action", f.action()); }
        if (f.entityType() != null)    { w.append(" AND entity_type = :entityType");     p.put("entityType", f.entityType()); }
        if (f.entityId() != null)      { w.append(" AND entity_id = :entityId");         p.put("entityId", f.entityId()); }
        if (f.actorId() != null)       { w.append(" AND actor_id = :actorId");           p.put("actorId", f.actorId()); }
        if (f.result() != null)        { w.append(" AND result = :result");              p.put("result", f.result()); }
        if (f.correlationId() != null) { w.append(" AND correlation_id = :correlationId"); p.put("correlationId", f.correlationId()); }
        return w.toString();
    }

    @Override
    public AuditPage find(AuditFilter f, int page, int size) {
        Map<String, Object> p = new HashMap<>();
        String w = where(f, p);
        long total = jdbc.sql("SELECT count(*) FROM audit_records" + w).params(p).query(Long.class).single();
        p.put("limit", size);
        p.put("offset", (long) page * size);
        List<AuditRecord> rows = jdbc.sql("SELECT " + COLS + " FROM audit_records" + w
                + " ORDER BY occurred_at DESC, audit_id LIMIT :limit OFFSET :offset")
            .params(p)
            .query((rs, n) -> new AuditRecord(
                rs.getObject("audit_id", UUID.class), rs.getString("correlation_id"),
                rs.getObject("actor_id", UUID.class), rs.getString("actor_type"),
                rs.getString("username"), rs.getString("role_snapshot"), rs.getString("service_name"),
                rs.getString("action"), rs.getString("entity_type"), rs.getObject("entity_id", UUID.class),
                rs.getString("before_state"), rs.getString("after_state"), rs.getString("reason"),
                rs.getString("result"), rs.getObject("occurred_at", OffsetDateTime.class),
                rs.getString("source")))
            .list();
        return new AuditPage(rows, total);
    }
}
