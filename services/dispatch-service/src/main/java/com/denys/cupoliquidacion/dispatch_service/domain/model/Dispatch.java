package com.denys.cupoliquidacion.dispatch_service.domain.model;

import com.denys.cupoliquidacion.dispatch_service.domain.enums.DispatchStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record Dispatch(UUID id, String code, UUID accountId, UUID responsibleUserId,
                       LocalDate dispatchDate, DispatchStatus status,
                       List<DispatchItem> items, UUID movementId, OffsetDateTime confirmedAt) {
    public Dispatch {
        if (items == null || items.isEmpty())
            throw new IllegalArgumentException("El despacho necesita al menos un producto");
    }
    public BigDecimal total() {
        return items.stream().map(DispatchItem::subtotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Dispatch confirmed(UUID movementId) {
        return new Dispatch(id, code, accountId, responsibleUserId, dispatchDate,
            DispatchStatus.CONFIRMADO, items, movementId, OffsetDateTime.now());
    }
}
