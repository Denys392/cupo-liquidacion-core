package com.denys.cupoliquidacion.accounts_service.application.usecase;

import com.denys.cupoliquidacion.accounts_service.application.port.input.ListLedgerUseCase;
import com.denys.cupoliquidacion.accounts_service.application.port.output.LedgerPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ListLedgerService implements ListLedgerUseCase {
    private final LedgerPort ledger;
    public ListLedgerService(LedgerPort ledger) { this.ledger = ledger; }

    @Override
    @Transactional(readOnly = true)
    public List<LedgerPort.Movement> list(UUID accountId, Instant from, Instant to) {
        return ledger.findByPeriod(accountId, from, to);
    }
}
