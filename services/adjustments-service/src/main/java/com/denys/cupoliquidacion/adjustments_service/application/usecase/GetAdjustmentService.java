package com.denys.cupoliquidacion.adjustments_service.application.usecase;

import com.denys.cupoliquidacion.adjustments_service.application.port.input.GetAdjustmentUseCase;
import com.denys.cupoliquidacion.adjustments_service.application.port.output.AdjustmentRepositoryPort;
import com.denys.cupoliquidacion.adjustments_service.domain.model.Adjustment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class GetAdjustmentService implements GetAdjustmentUseCase {
    private final AdjustmentRepositoryPort repo;
    public GetAdjustmentService(AdjustmentRepositoryPort repo) { this.repo = repo; }

    @Override
    @Transactional(readOnly = true)
    public Optional<Adjustment> find(UUID id) { return repo.findById(id); }
}
