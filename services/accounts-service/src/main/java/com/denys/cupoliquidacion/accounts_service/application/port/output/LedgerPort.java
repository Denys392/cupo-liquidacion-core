package com.denys.cupoliquidacion.accounts_service.application.port.output;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LedgerPort {
    record Entry(UUID id, UUID accountId, BigDecimal amount, UUID sourceId) {}
    record Movement(UUID id, String movementType, String direction, BigDecimal amount,
                    String sourceService, UUID sourceEntityId, Instant occurredAt) {}
    record Original(UUID id, UUID accountId, BigDecimal amount, String movementType, boolean reversed) {}

    Optional<BigDecimal> lockAvailableCredit(UUID accountId);
    Optional<Entry> findByKey(String key);
    Optional<BigDecimal> lockDebt(UUID accountId);
    void addMovement(Entry entry, String key, String type, String direction,
                     String sourceService, String sourceType);
    List<Movement> findByPeriod(UUID accountId, Instant from, Instant to);
    Optional<Original> findOriginal(UUID movementId);
    void addReversal(Entry entry, String key, UUID originalMovementId);
    void addCancellation(Entry entry, String key, UUID originalMovementId);
}
