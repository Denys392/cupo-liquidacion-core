package com.denys.cupoliquidacion.dispatch_service.application.usecase;

import com.denys.cupoliquidacion.dispatch_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.DispatchRepositoryPort;
import com.denys.cupoliquidacion.dispatch_service.domain.enums.DispatchStatus;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.DispatchNotFoundException;
import com.denys.cupoliquidacion.dispatch_service.domain.model.Dispatch;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ConfirmIntentService {
    private final DispatchRepositoryPort dispatches;
    private final AuditPort audit;

    public ConfirmIntentService(DispatchRepositoryPort dispatches, AuditPort audit) {
        this.dispatches = dispatches; this.audit = audit;
    }

    @Transactional
    public void markConfirmRequested(UUID id) {
        dispatches.markConfirmRequested(id);
    }

    @Transactional
    public Dispatch complete(UUID id, UUID movementId, UUID actorId, String correlationId) {
        Dispatch d = dispatches.findByIdForUpdate(id).orElseThrow(DispatchNotFoundException::new);
        if (d.status() == DispatchStatus.CONFIRMADO) return d;   // otro hilo ya lo hizo
        dispatches.markConfirmed(id, movementId);
        audit.record(correlationId, actorId, "CONFIRM_DISPATCH", id, "SUCCESS", null);
        return d.confirmed(movementId);
    }

    @Transactional
    public void reject(UUID id, UUID actorId, String correlationId) {
        dispatches.clearConfirmRequested(id);
        audit.record(correlationId, actorId, "CONFIRM_DISPATCH", id, "REJECTED", "Cupo insuficiente");
    }
}
