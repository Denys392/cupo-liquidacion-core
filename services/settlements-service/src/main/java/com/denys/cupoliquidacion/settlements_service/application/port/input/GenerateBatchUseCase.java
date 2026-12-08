package com.denys.cupoliquidacion.settlements_service.application.port.input;

import com.denys.cupoliquidacion.settlements_service.domain.enums.GenerationType;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface GenerateBatchUseCase {
    record Summary(LocalDate periodStart, int generated, int existing, int omitted,
                   int failed, List<UUID> failedAccounts) {}
    Summary run(LocalDate periodStart, UUID actorId, GenerationType type, String correlationId);
}
