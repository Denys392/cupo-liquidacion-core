package com.denys.cupoliquidacion.payments_service.application.port.input;

import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentMethod;
import com.denys.cupoliquidacion.payments_service.domain.model.Payment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public interface RegisterPaymentUseCase {
    record Command(UUID settlementId, BigDecimal amount, LocalDate paymentDate,
                   PaymentMethod method, String reference, UUID actorId,
                   String idempotencyKey, String correlationId) {}
    Payment register(Command c);
}
