package com.denys.cupoliquidacion.settlements_service.application.port.input;

import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;

import java.util.UUID;

public interface ReversePaymentUseCase {
    Settlement reverse(UUID settlementId, UUID paymentId, String correlationId);
}
