package com.denys.cupoliquidacion.payments_service.application.port.input;

import com.denys.cupoliquidacion.payments_service.domain.model.Reversal;

import java.util.UUID;

public interface ReversePaymentUseCase {
    Reversal reverse(UUID paymentId, String reason, UUID actorId, String correlationId);
}
