package com.denys.cupoliquidacion.catalog_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.catalog_service.application.port.output.AuditPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public class AuditPersistenceAdapter implements AuditPort {
    private final JdbcClient jdbc;

    public AuditPersistenceAdapter(JdbcClient jdbc) { this.jdbc = jdbc; }

    public void record(String correlationId, UUID actorId, String action, UUID entityId) {
        jdbc.sql("""
                INSERT INTO audit_records (audit_id, correlation_id, actor_id, actor_type,
                    service_name, action, entity_type, entity_id, result, source)
                VALUES (?, ?, ?, 'USER', 'catalog-service', ?, 'Product', ?, 'SUCCESS', 'REST')
                """).params(UUID.randomUUID(), correlationId, actorId, action, entityId).update();
    }
}
