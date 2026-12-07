package com.denys.cupoliquidacion.adjustments_service.application.port.output;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DispatchPort {
    record Line(UUID id, UUID productId, BigDecimal quantity, BigDecimal unitPrice) {}
    record Info(UUID id, UUID accountId, String status, List<Line> items) {}
    Optional<Info> find(UUID dispatchId);
}
