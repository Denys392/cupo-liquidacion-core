package com.denys.cupoliquidacion.adjustments_service.application.port.output;

import java.math.BigDecimal;
import java.util.UUID;

public interface AccountsPort {
    UUID credit(UUID accountId, BigDecimal amount, UUID adjustmentId, String key);
}
