package com.denys.cupoliquidacion.adjustments_service.application.port.output;

import java.util.UUID;

public interface AuditPort {
    void record(String correlationId, UUID actorId, String action, UUID entityId,
                String result, String reason);
}
