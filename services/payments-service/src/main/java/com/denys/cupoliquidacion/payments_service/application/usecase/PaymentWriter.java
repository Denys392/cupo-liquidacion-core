package com.denys.cupoliquidacion.payments_service.application.usecase;

import com.denys.cupoliquidacion.payments_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.PaymentRepositoryPort;
import com.denys.cupoliquidacion.payments_service.domain.model.Payment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PaymentWriter {
    private final PaymentRepositoryPort repo;
    private final AuditPort audit;

    public PaymentWriter(PaymentRepositoryPort repo, AuditPort audit) {
        this.repo = repo; this.audit = audit;
    }

    private String actorType(String source) { return "SCHEDULER".equals(source) ? "SYSTEM" : "USER"; }

    @Transactional
    public boolean insert(Payment p, String corr) {
        if (!repo.insertIfAbsent(p)) return false;
        audit.record(new AuditPort.Event("REGISTER_PAYMENT", p.id(), null, "PENDIENTE",
            "importe " + p.amount(), p.registeredBy(), "USER", "OK", "API", corr));
        return true;
    }

    @Transactional
    public void complete(Payment p, UUID movementId, String source, String corr) {
        if (repo.complete(p.id(), movementId))
            audit.record(new AuditPort.Event("REGISTER_PAYMENT", p.id(), "PENDIENTE", "APLICADO",
                null, p.registeredBy(), actorType(source), "OK", source, corr));
    }

    @Transactional
    public void reject(Payment p, String reason, String source, String corr) {
        if (repo.reject(p.id()))
            audit.record(new AuditPort.Event("REGISTER_PAYMENT", p.id(), "PENDIENTE", "RECHAZADO",
                reason, p.registeredBy(), actorType(source), "RECHAZADO", source, corr));
    }
}
