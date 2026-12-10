package com.denys.cupoliquidacion.payments_service;

import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentMethod;
import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentStatus;
import com.denys.cupoliquidacion.payments_service.domain.model.Payment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

final class PaymentFixtures {
    static Payment payment(UUID id, PaymentStatus status) {
        return new Payment(id, UUID.randomUUID(), UUID.randomUUID(), new BigDecimal("500"),
            LocalDate.of(2026, 12, 8), PaymentMethod.EFECTIVO, null, UUID.randomUUID(),
            status, UUID.randomUUID(), "pago-001");
    }
}
