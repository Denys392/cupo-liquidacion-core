package com.denys.cupoliquidacion.adjustments_service.application.usecase;

import com.denys.cupoliquidacion.adjustments_service.application.port.input.ListAdjustmentsUseCase;
import com.denys.cupoliquidacion.adjustments_service.application.port.output.AdjustmentRepositoryPort;
import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentStatus;
import com.denys.cupoliquidacion.adjustments_service.domain.model.Adjustment;
import com.denys.cupoliquidacion.adjustments_service.domain.model.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ListAdjustmentsService implements ListAdjustmentsUseCase {
    private final AdjustmentRepositoryPort repo;
    public ListAdjustmentsService(AdjustmentRepositoryPort repo) { this.repo = repo; }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Adjustment> list(UUID dispatchId, AdjustmentStatus status, int page, int size) {
        return new PageResult<>(repo.list(dispatchId, status, page, size),
            page, size, repo.count(dispatchId, status));
    }
}
