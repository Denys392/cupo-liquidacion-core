package com.denys.cupoliquidacion.settlements_service.application.port.input;

import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;

import java.util.UUID;

public interface AnnulSettlementUseCase {
    Settlement annul(UUID id, String reason, UUID actorId, String correlationId);
}
