package com.denys.cupoliquidacion.payments_service.application.port.output;

import com.denys.cupoliquidacion.payments_service.domain.model.Reversal;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReversalRepositoryPort {
    boolean insertIfAbsent(Reversal r);
    Optional<Reversal> findById(UUID id);
    Optional<Reversal> findActiveByPayment(UUID paymentId);
    boolean complete(UUID reversalId, UUID ledgerEntryId);   // reversión y pago en una transacción
    boolean reject(UUID reversalId);
    List<UUID> findStuck(Duration olderThan);
}
