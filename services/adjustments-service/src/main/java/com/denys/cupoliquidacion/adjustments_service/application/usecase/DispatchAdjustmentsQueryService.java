package com.denys.cupoliquidacion.adjustments_service.application.usecase;

import com.denys.cupoliquidacion.adjustments_service.application.port.output.AdjustmentRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class DispatchAdjustmentsQueryService {
    private final AdjustmentRepositoryPort repo;

    public DispatchAdjustmentsQueryService(AdjustmentRepositoryPort repo) {
        this.repo = repo;
    }

    @Transactional(readOnly = true)
    public boolean hasActive(UUID dispatchId) {
        return repo.hasActiveForDispatch(dispatchId);
    }
}
