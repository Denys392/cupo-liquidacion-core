package com.denys.cupoliquidacion.dispatch_service.application.port.output;

import java.math.BigDecimal;
import java.util.UUID;

public interface AccountsPort {
    UUID charge(UUID accountId, BigDecimal amount, UUID dispatchId, String idempotencyKey);
    UUID cancel(UUID accountId, BigDecimal amount, UUID dispatchId, UUID originalMovementId, String key);
}
