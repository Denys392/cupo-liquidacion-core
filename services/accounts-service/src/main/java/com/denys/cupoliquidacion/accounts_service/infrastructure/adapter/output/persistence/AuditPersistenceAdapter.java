package com.denys.cupoliquidacion.accounts_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.accounts_service.application.port.output.AuditPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public class AuditPersistenceAdapter implements AuditPort {
    private final JdbcClient jdbc;

    public AuditPersistenceAdapter(JdbcClient jdbc) { this.jdbc = jdbc; }

    public void accountCreated(String correlationId, UUID actorId, UUID accountId) {
        jdbc.sql("""
                INSERT INTO audit_records (audit_id, correlation_id, actor_id, actor_type,
                    service_name, action, entity_type, entity_id, result, source)
                VALUES (?, ?, ?, 'USER', 'accounts-service', 'CREATE_ACCOUNT',
                    'CustomerAccount', ?, 'SUCCESS', 'REST')
                """)
            .params(UUID.randomUUID(), correlationId, actorId, accountId)
            .update();
    }

    public void charge(String correlationId, UUID actorId, UUID accountId, boolean success) {
        jdbc.sql("""
            INSERT INTO audit_records (audit_id, correlation_id, actor_id, actor_type,
                service_name, action, entity_type, entity_id, reason, result, source)
            VALUES (?, ?, ?, 'USER', 'accounts-service', 'REGISTER_CHARGE',
                'CustomerAccount', ?, ?, ?, 'REST')
            """)
            .params(UUID.randomUUID(), correlationId, actorId, accountId,
                success ? null : "Cupo insuficiente", success ? "SUCCESS" : "REJECTED")
            .update();
    }

    public void movement(String correlationId, UUID actorId, UUID accountId,
                         String action, String reason, boolean success) {
        jdbc.sql("""
            INSERT INTO audit_records (audit_id, correlation_id, actor_id, actor_type,
                service_name, action, entity_type, entity_id, reason, result, source)
            VALUES (?, ?, ?, 'USER', 'accounts-service', ?,
                'CustomerAccount', ?, ?, ?, 'REST')
            """)
            .params(UUID.randomUUID(), correlationId, actorId, action, accountId,
                reason, success ? "SUCCESS" : "REJECTED")
            .update();
    }
}
