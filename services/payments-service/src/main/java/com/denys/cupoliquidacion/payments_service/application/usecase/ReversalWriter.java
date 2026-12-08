package com.denys.cupoliquidacion.payments_service.application.usecase;

import com.denys.cupoliquidacion.payments_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.ReversalRepositoryPort;
import com.denys.cupoliquidacion.payments_service.domain.model.Reversal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ReversalWriter {
    private final ReversalRepositoryPort repo;
    private final AuditPort audit;

    public ReversalWriter(ReversalRepositoryPort repo, AuditPort audit) {
        this.repo = repo; this.audit = audit;
    }

    private String actorType(String source) { return "SCHEDULER".equals(source) ? "SYSTEM" : "USER"; }

    @Transactional
    public boolean insert(Reversal r, String corr) {
        if (!repo.insertIfAbsent(r)) return false;
        audit.record(new AuditPort.Event("REVERSE_PAYMENT", r.paymentId(), "APLICADO", "APLICADO",
            "reversión solicitada: " + r.reason(), r.requestedBy(), "USER", "OK", "API", corr));
        return true;
    }

    @Transactional
    public void complete(Reversal r, UUID movementId, String source, String corr) {
        if (repo.complete(r.id(), movementId))
            audit.record(new AuditPort.Event("REVERSE_PAYMENT", r.paymentId(), "APLICADO", "REVERTIDO",
                r.reason(), r.requestedBy(), actorType(source), "OK", source, corr));
    }

    @Transactional
    public void reject(Reversal r, String why, String source, String corr) {
        if (repo.reject(r.id()))
            audit.record(new AuditPort.Event("REVERSE_PAYMENT", r.paymentId(), "APLICADO", "APLICADO",
                why, r.requestedBy(), actorType(source), "RECHAZADO", source, corr));
    }
}
