package com.denys.cupoliquidacion.dispatch_service.application.port.input;

import com.denys.cupoliquidacion.dispatch_service.domain.model.Dispatch;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface CreateDispatchUseCase {
    record ItemInput(UUID productId, BigDecimal quantity) {}
    Dispatch create(UUID accountId, LocalDate date, List<ItemInput> items,
                    UUID actorId, String correlationId);
}
