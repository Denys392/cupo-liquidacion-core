package com.denys.cupoliquidacion.settlements_service.application.usecase;

import com.denys.cupoliquidacion.settlements_service.application.port.input.ListSettlementsUseCase;
import com.denys.cupoliquidacion.settlements_service.application.port.output.SettlementRepositoryPort;
import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.model.PageResult;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ListSettlementsService implements ListSettlementsUseCase {
    private final SettlementRepositoryPort repo;
    public ListSettlementsService(SettlementRepositoryPort repo) { this.repo = repo; }

    @Override @Transactional(readOnly = true)
    public PageResult<Settlement> list(UUID accountId, OperationalStatus status, int page, int size) {
        return new PageResult<>(repo.list(accountId, status, page, size), page, size,
            repo.count(accountId, status));
    }
}
