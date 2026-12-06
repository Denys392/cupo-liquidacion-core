package com.denys.cupoliquidacion.accounts_service.application.port.output;

import java.util.UUID;

public interface AuditPort {
    void accountCreated(String correlationId, UUID actorId, UUID accountId);
    void charge(String correlationId, UUID actorId, UUID accountId, boolean success);
    void movement(String correlationId, UUID actorId, UUID accountId,
                  String action, String reason, boolean success);
}
