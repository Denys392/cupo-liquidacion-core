package com.denys.cupoliquidacion.payments_service.application.port.output;

import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentStatus;
import com.denys.cupoliquidacion.payments_service.domain.model.Payment;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepositoryPort {
    boolean insertIfAbsent(Payment p);
    Optional<Payment> findById(UUID id);
    Optional<Payment> findByKey(String key);
    boolean complete(UUID id, UUID ledgerEntryId);
    boolean reject(UUID id);
    List<UUID> findStuck(Duration olderThan);
    List<Payment> list(UUID settlementId, PaymentStatus status, int page, int size);
    long count(UUID settlementId, PaymentStatus status);
}
