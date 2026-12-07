package com.denys.cupoliquidacion.adjustments_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.adjustments_service.application.port.output.AuditPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public class AuditPersistenceAdapter implements AuditPort {
    private final JdbcClient jdbc;
    public AuditPersistenceAdapter(JdbcClient jdbc) { this.jdbc = jdbc; }

    public void record(String correlationId, UUID actorId, String action, UUID entityId,
                       String result, String reason) {
        jdbc.sql("""
                INSERT INTO audit_records (audit_id, correlation_id, actor_id, actor_type,
                    service_name, action, entity_type, entity_id, reason, result, source)
                VALUES (?, ?, ?, 'USER', 'adjustments-service', ?, 'Adjustment', ?, ?, ?, 'REST')
                """).params(UUID.randomUUID(), correlationId, actorId, action, entityId,
            reason, result).update();
    }
}
