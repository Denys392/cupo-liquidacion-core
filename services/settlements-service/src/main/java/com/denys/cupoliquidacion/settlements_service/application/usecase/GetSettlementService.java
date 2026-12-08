package com.denys.cupoliquidacion.settlements_service.application.usecase;

import com.denys.cupoliquidacion.settlements_service.application.port.input.GetSettlementUseCase;
import com.denys.cupoliquidacion.settlements_service.application.port.output.SettlementRepositoryPort;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class GetSettlementService implements GetSettlementUseCase {
    private final SettlementRepositoryPort repo;
    public GetSettlementService(SettlementRepositoryPort repo) { this.repo = repo; }

    @Override @Transactional(readOnly = true)
    public Optional<Settlement> find(UUID id) { return repo.findById(id); }
}
