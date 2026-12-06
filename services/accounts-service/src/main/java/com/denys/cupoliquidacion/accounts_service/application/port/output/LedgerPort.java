package com.denys.cupoliquidacion.accounts_service.application.port.output;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface LedgerPort {
    record Entry(UUID id, UUID accountId, BigDecimal amount, UUID sourceId) {}

    Optional<BigDecimal> lockAvailableCredit(UUID accountId);
    Optional<Entry> findByKey(String key);
    Optional<BigDecimal> lockDebt(UUID accountId);
    void addMovement(Entry entry, String key, String type, String direction,
                     String sourceService, String sourceType);
}
