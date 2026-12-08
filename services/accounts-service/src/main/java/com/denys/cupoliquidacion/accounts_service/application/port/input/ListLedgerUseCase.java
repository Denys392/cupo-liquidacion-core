package com.denys.cupoliquidacion.accounts_service.application.port.input;

import com.denys.cupoliquidacion.accounts_service.application.port.output.LedgerPort;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ListLedgerUseCase {
    List<LedgerPort.Movement> list(UUID accountId, Instant from, Instant to);
}
