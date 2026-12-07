package com.denys.cupoliquidacion.adjustments_service.application.port.input;

import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentType;
import com.denys.cupoliquidacion.adjustments_service.domain.model.Adjustment;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface CreateAdjustmentUseCase {
    record ItemInput(UUID dispatchItemId, BigDecimal quantity) {}
    Adjustment create(UUID dispatchId, AdjustmentType type, String reason,
                      List<ItemInput> items, UUID actorId, String correlationId);
}
