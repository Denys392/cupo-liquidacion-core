package com.denys.cupoliquidacion.dispatch_service.application.port.input;

import com.denys.cupoliquidacion.dispatch_service.domain.model.Dispatch;

import java.util.UUID;

public interface CancelDispatchUseCase {
    Dispatch cancel(UUID id, String reason, UUID actorId, String correlationId);
}
