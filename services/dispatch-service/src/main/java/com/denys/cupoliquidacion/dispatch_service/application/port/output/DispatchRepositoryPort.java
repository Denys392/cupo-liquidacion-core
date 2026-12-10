package com.denys.cupoliquidacion.dispatch_service.application.port.output;

import com.denys.cupoliquidacion.dispatch_service.domain.enums.DispatchStatus;
import com.denys.cupoliquidacion.dispatch_service.domain.model.Dispatch;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DispatchRepositoryPort {
    void create(Dispatch d);
    Optional<Dispatch> findById(UUID id);
    Optional<Dispatch> findByIdForUpdate(UUID id);
    void markConfirmed(UUID id, UUID movementId);
    List<Dispatch> list(UUID accountId, DispatchStatus status, int page, int size);
    long count(UUID accountId, DispatchStatus status);
    void markConfirmRequested(UUID id);
    void clearConfirmRequested(UUID id);
    List<UUID> findStuck(Duration olderThan);
    void markCancelRequested(UUID id, String reason, UUID by);
    void clearCancelRequested(UUID id);
    void markCancelled(UUID id, UUID movementId);
}
