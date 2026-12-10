package com.denys.cupoliquidacion.settlements_service.application.usecase;

import com.denys.cupoliquidacion.settlements_service.application.port.output.SettlementRepositoryPort;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.UUID;

@Service
public class LedgerEntryQueryService {
    private final SettlementRepositoryPort repo;

    public LedgerEntryQueryService(SettlementRepositoryPort repo) {
        this.repo = repo;
    }

    public boolean isSettled(UUID entryId) {
        return !repo.alreadySettled(Set.of(entryId)).isEmpty();
    }
}
