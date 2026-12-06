package com.denys.cupoliquidacion.identity_service.application.port.output;

import java.util.UUID;

public interface AuditPort {
    void recordLogin(String correlationId, UUID actorId, String username,
                     String roles, boolean success);
    void recordUserCreated(String correlationId, UUID actorId, UUID newUserId);
    void recordRejected(String correlationId, UUID actorId, String action, String reason);
    void recordSession(String correlationId, UUID actorId, String action, String result);
}
