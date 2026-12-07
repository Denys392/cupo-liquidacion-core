package com.denys.cupoliquidacion.adjustments_service.domain.model;

import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentStatus;
import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentType;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record Adjustment(UUID id, UUID dispatchId, UUID accountId, AdjustmentType type,
                         String reason, AdjustmentStatus status, UUID requestedBy,
                         List<AdjustmentItem> items, UUID movementId) {
    public Adjustment {
        if (items == null || items.isEmpty())
            throw new IllegalArgumentException("La solicitud necesita al menos un producto");
        if (reason == null || reason.isBlank())
            throw new IllegalArgumentException("El motivo es obligatorio");
    }
    public BigDecimal total() {
        return items.stream().map(AdjustmentItem::total).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
