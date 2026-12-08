package com.denys.cupoliquidacion.payments_service.application.port.output;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface SettlementsPort {
    record Info(UUID id, UUID accountId, String status, BigDecimal outstanding) {
        public boolean payable() { return "ABIERTA".equals(status) || "EN_REVISION".equals(status); }
    }
    Optional<Info> find(UUID settlementId);
    void apply(UUID settlementId, UUID paymentId, BigDecimal amount);
    void reverse(UUID settlementId, UUID paymentId);
}
