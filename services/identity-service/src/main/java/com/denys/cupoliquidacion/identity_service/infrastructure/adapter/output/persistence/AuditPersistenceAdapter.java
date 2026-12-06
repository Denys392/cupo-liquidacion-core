package com.denys.cupoliquidacion.identity_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.identity_service.application.port.output.AuditPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public class AuditPersistenceAdapter implements AuditPort {
    private final JdbcClient jdbc;

    public AuditPersistenceAdapter(JdbcClient jdbc) { this.jdbc = jdbc; }

    @Override
    public void recordLogin(String correlationId, UUID actorId, String username,
                            String roles, boolean success) {
        jdbc.sql("""
                INSERT INTO audit_records (audit_id, correlation_id, actor_id, actor_type,
                    username, role_snapshot, service_name, action, reason, result, source)
                VALUES (?, ?, ?, 'USER', ?, ?, 'identity-service', 'LOGIN', ?, ?, 'REST')
                """)
            .params(UUID.randomUUID(), correlationId, actorId, username, roles,
                success ? null : "Credenciales no válidas",
                success ? "SUCCESS" : "REJECTED")
            .update();
    }
}
