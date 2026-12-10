package com.denys.cupoliquidacion.dispatch_service.application.usecase;

import com.denys.cupoliquidacion.dispatch_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.DispatchRepositoryPort;
import com.denys.cupoliquidacion.dispatch_service.domain.enums.DispatchStatus;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.DispatchNotFoundException;
import com.denys.cupoliquidacion.dispatch_service.domain.model.Dispatch;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CancelIntentService {
    private final DispatchRepositoryPort dispatches;
    private final AuditPort audit;
    public CancelIntentService(DispatchRepositoryPort d, AuditPort a) { this.dispatches = d; this.audit = a; }

    @Transactional
    public void mark(UUID id, String reason, UUID by) { dispatches.markCancelRequested(id, reason, by); }

    @Transactional
    public void clear(UUID id) { dispatches.clearCancelRequested(id); }

    @Transactional
    public Dispatch complete(UUID id, UUID movementId, UUID actor, String corr, String reason) {
        Dispatch d = dispatches.findByIdForUpdate(id).orElseThrow(DispatchNotFoundException::new);
        if (d.status() == DispatchStatus.CANCELADO) return d;
        dispatches.markCancelled(id, movementId);
        audit.record(corr, actor, "CANCEL_DISPATCH", id, "SUCCESS", reason);
        return dispatches.findById(id).orElseThrow();
    }

    @Transactional
    public void rejected(UUID id, UUID actor, String corr, String why) {
        audit.record(corr, actor, "CANCEL_DISPATCH", id, "REJECTED", why);
    }
}
