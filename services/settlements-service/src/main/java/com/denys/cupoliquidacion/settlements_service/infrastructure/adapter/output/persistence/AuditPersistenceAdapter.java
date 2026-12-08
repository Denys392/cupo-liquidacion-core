package com.denys.cupoliquidacion.settlements_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.settlements_service.application.port.output.AuditPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Repository
public class AuditPersistenceAdapter implements AuditPort {
    private final JdbcClient jdbc;
    public AuditPersistenceAdapter(JdbcClient jdbc) { this.jdbc = jdbc; }

    @Override
    public void record(Event e) { insert(e); }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordRejected(Event e) { insert(e); }

    private void insert(Event e) {
        jdbc.sql("""
                INSERT INTO audit_records (audit_id, correlation_id, actor_id, actor_type,
                    service_name, action, entity_type, entity_id, before_state, after_state,
                    reason, result, source)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)
                """).params(UUID.randomUUID(), e.correlationId(), e.actorId(), e.actorType(),
            "settlements-service", e.action(), "Settlement", e.entityId(),
            e.before(), e.after(), e.reason(), e.result(), e.source()).update();
    }
}
