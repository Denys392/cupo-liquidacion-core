package com.denys.cupoliquidacion.adjustments_service.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

public record AdjustmentItem(UUID id, UUID dispatchItemId, UUID productId,
                             BigDecimal quantity, BigDecimal unitAmount) {
    public BigDecimal total() {
        return quantity.multiply(unitAmount).setScale(2, RoundingMode.HALF_UP);
    }
}
