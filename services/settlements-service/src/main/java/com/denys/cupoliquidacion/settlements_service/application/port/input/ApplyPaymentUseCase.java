package com.denys.cupoliquidacion.settlements_service.application.port.input;

import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;

import java.math.BigDecimal;
import java.util.UUID;

public interface ApplyPaymentUseCase {
    Settlement apply(UUID settlementId, UUID paymentId, BigDecimal amount, String correlationId);
}
