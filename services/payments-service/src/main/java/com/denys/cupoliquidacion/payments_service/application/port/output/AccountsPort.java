package com.denys.cupoliquidacion.payments_service.application.port.output;

import java.math.BigDecimal;
import java.util.UUID;

public interface AccountsPort {
    UUID credit(UUID accountId, BigDecimal amount, UUID paymentId, String key);
    UUID reverse(UUID accountId, BigDecimal amount, UUID reversalId, UUID originalMovementId, String key);
}
