package com.denys.cupoliquidacion.dispatch_service.application.port.input;

import com.denys.cupoliquidacion.dispatch_service.domain.model.Dispatch;

import java.util.UUID;

public interface ConfirmDispatchUseCase {
    Dispatch confirm(UUID dispatchId, UUID actorId, String correlationId);
}
