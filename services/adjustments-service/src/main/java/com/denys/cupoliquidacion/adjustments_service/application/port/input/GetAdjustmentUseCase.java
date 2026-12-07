package com.denys.cupoliquidacion.adjustments_service.application.port.input;

import com.denys.cupoliquidacion.adjustments_service.domain.model.Adjustment;

import java.util.Optional;
import java.util.UUID;

public interface GetAdjustmentUseCase {
    Optional<Adjustment> find(UUID id);
}
