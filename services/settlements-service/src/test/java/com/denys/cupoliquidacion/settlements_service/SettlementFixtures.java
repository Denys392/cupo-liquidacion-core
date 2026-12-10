package com.denys.cupoliquidacion.settlements_service;

import com.denys.cupoliquidacion.settlements_service.domain.enums.GenerationType;
import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.enums.PaymentStatus;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

final class SettlementFixtures {
    static Settlement settlement(UUID id, OperationalStatus status, String outstanding) {
        BigDecimal o = new BigDecimal(outstanding);
        return new Settlement(id, UUID.randomUUID(), LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 6),
            GenerationType.MANUAL, status, PaymentStatus.PENDIENTE,
            o, BigDecimal.ZERO, o, BigDecimal.ZERO, o, null, List.of());
    }
}
