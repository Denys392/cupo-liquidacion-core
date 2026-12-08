package com.denys.cupoliquidacion.settlements_service.application.port.input;

import com.denys.cupoliquidacion.settlements_service.domain.enums.GenerationType;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;

import java.time.LocalDate;
import java.util.UUID;

public interface GenerateSettlementUseCase {
    record Result(Settlement settlement, boolean created) {}
    Result generate(UUID accountId, LocalDate periodStart, UUID actorId,
                    GenerationType type, String correlationId);
}
