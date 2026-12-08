package com.denys.cupoliquidacion.settlements_service.application.usecase;

import com.denys.cupoliquidacion.settlements_service.application.port.input.ReversePaymentUseCase;
import com.denys.cupoliquidacion.settlements_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.settlements_service.application.port.output.SettlementRepositoryPort;
import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.exception.AppliedPaymentNotFoundException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.InvalidStateException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.SettlementNotFoundException;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ReversePaymentService implements ReversePaymentUseCase {
    private final SettlementRepositoryPort repo;
    private final AuditPort audit;

    public ReversePaymentService(SettlementRepositoryPort repo, AuditPort audit) {
        this.repo = repo; this.audit = audit;
    }

    @Override
    @Transactional
    public Settlement reverse(UUID id, UUID paymentId, String correlationId) {
        var s = repo.findById(id).orElseThrow(SettlementNotFoundException::new);
        var p = repo.findPayment(paymentId).filter(x -> x.settlementId().equals(id))
            .orElseThrow(AppliedPaymentNotFoundException::new);
        if (p.reversed()) return s;                                    // idempotente

        String before = s.paymentStatus().name();
        if (s.status() != OperationalStatus.ABIERTA && s.status() != OperationalStatus.EN_REVISION) {
            audit.recordRejected(new AuditPort.Event("REVERSE_PAYMENT", id, before, before,
                "Liquidación cerrada o anulada (pago " + paymentId + ")", null, "SERVICE",
                "RECHAZADO", "API", correlationId));
            throw new InvalidStateException();
        }
        if (!repo.markPaymentReversed(paymentId)) return repo.findById(id).orElseThrow();
        if (!repo.releasePayment(id, p.amount())) throw new InvalidStateException();   // rollback

        var updated = repo.findById(id).orElseThrow();
        audit.record(new AuditPort.Event("REVERSE_PAYMENT", id, before, updated.paymentStatus().name(),
            "pago " + paymentId + " por " + p.amount(), null, "SERVICE", "OK", "API", correlationId));
        return updated;
    }
}
