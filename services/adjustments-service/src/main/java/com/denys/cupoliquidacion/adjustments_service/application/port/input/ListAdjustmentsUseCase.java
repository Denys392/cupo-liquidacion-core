package com.denys.cupoliquidacion.adjustments_service.application.port.input;

import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentStatus;
import com.denys.cupoliquidacion.adjustments_service.domain.model.Adjustment;
import com.denys.cupoliquidacion.adjustments_service.domain.model.PageResult;

import java.util.UUID;

public interface ListAdjustmentsUseCase {
    PageResult<Adjustment> list(UUID dispatchId, AdjustmentStatus status, int page, int size);
}
