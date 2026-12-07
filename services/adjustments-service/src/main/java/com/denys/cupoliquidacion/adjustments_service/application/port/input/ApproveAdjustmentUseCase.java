package com.denys.cupoliquidacion.adjustments_service.application.port.input;

import com.denys.cupoliquidacion.adjustments_service.domain.model.Adjustment;

import java.util.UUID;

public interface ApproveAdjustmentUseCase {
    Adjustment approve(UUID id, String reason, UUID actorId, String correlationId);
}
