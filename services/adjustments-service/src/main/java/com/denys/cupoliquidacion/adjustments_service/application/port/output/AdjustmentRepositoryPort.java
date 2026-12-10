package com.denys.cupoliquidacion.adjustments_service.application.port.output;

import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentStatus;
import com.denys.cupoliquidacion.adjustments_service.domain.model.Adjustment;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AdjustmentRepositoryPort {
    void lockDispatch(UUID dispatchId);
    BigDecimal reservedQuantity(UUID dispatchItemId);
    void create(Adjustment a);
    Optional<Adjustment> findById(UUID id);
    boolean markApproveRequested(UUID id, UUID approver, String reason);
    boolean complete(UUID id, UUID movementId);
    Optional<Intent> findIntent(UUID id);

    record Intent(UUID by, String reason) {}

    boolean reject(UUID id, UUID decidedBy, String reason);
    void clearApproveRequested(UUID id);
    List<UUID> findStuck(Duration olderThan);
    List<Adjustment> list(UUID dispatchId, AdjustmentStatus status, int page, int size);
    long count(UUID dispatchId, AdjustmentStatus status);
    boolean hasActiveForDispatch(UUID dispatchId);
}
