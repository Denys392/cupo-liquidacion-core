package com.denys.cupoliquidacion.payments_service.domain.model;

import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentMethod;
import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record Payment(UUID id, UUID settlementId, UUID accountId, BigDecimal amount,
                      LocalDate paymentDate, PaymentMethod method, String reference,
                      UUID registeredBy, PaymentStatus status, UUID ledgerEntryId,
                      String idempotencyKey) {

    public static Payment create(UUID settlementId, UUID accountId, BigDecimal amount,
                                 LocalDate date, PaymentMethod method, String reference,
                                 UUID by, String key) {
        if (amount == null || amount.signum() <= 0)
            throw new IllegalArgumentException("El importe debe ser mayor que cero");   // RN-047
        return new Payment(UUID.randomUUID(), settlementId, accountId, amount, date, method,
            reference, by, PaymentStatus.PENDIENTE, null, key);
    }
}
