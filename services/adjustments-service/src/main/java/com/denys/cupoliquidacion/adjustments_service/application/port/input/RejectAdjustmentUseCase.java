package com.denys.cupoliquidacion.adjustments_service.application.port.input;

import java.util.UUID;

public interface RejectAdjustmentUseCase {
    void reject(UUID id, String reason, UUID actorId, String correlationId);
}
