package com.denys.cupoliquidacion.dispatch_service.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

public record DispatchItem(UUID id, UUID productId, String productCode, String productName,
                           BigDecimal quantity, BigDecimal unitPrice) {
    public BigDecimal subtotal() {
        return quantity.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
    }
}
