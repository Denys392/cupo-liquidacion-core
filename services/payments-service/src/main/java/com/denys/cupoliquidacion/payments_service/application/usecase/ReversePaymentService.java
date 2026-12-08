package com.denys.cupoliquidacion.payments_service.application.usecase;

import com.denys.cupoliquidacion.payments_service.application.port.input.ReversePaymentUseCase;
import com.denys.cupoliquidacion.payments_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.PaymentRepositoryPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.ReversalRepositoryPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.SettlementsPort;
import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentStatus;
import com.denys.cupoliquidacion.payments_service.domain.enums.ReversalStatus;
import com.denys.cupoliquidacion.payments_service.domain.exception.PaymentNotFoundException;
import com.denys.cupoliquidacion.payments_service.domain.exception.PaymentNotReversibleException;
import com.denys.cupoliquidacion.payments_service.domain.exception.SettlementLockedException;
import com.denys.cupoliquidacion.payments_service.domain.exception.SettlementNotFoundException;
import com.denys.cupoliquidacion.payments_service.domain.model.Reversal;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ReversePaymentService implements ReversePaymentUseCase {
    private final PaymentRepositoryPort payments;
    private final ReversalRepositoryPort reversals;
    private final SettlementsPort settlements;
    private final ReversalWriter writer;
    private final ReversalProcessor processor;
    private final AuditPort audit;

    public ReversePaymentService(PaymentRepositoryPort payments, ReversalRepositoryPort reversals,
                                 SettlementsPort settlements, ReversalWriter writer,
                                 ReversalProcessor processor, AuditPort audit) {
        this.payments = payments; this.reversals = reversals; this.settlements = settlements;
        this.writer = writer; this.processor = processor; this.audit = audit;
    }

    private void rejected(UUID paymentId, String why, UUID actor, String corr) {
        audit.recordRejected(new AuditPort.Event("REVERSE_PAYMENT", paymentId, null, null, why,
            actor, "USER", "RECHAZADO", "API", corr));
    }

    @Override
    public Reversal reverse(UUID paymentId, String reason, UUID actorId, String corr) {
        var p = payments.findById(paymentId).orElseThrow(PaymentNotFoundException::new);

        var active = reversals.findActiveByPayment(paymentId);
        if (active.isPresent()) {
            var r = active.get();
            return r.status() == ReversalStatus.COMPLETADA ? r : processor.process(r.id(), "API", corr);
        }

        if (p.status() != PaymentStatus.APLICADO) {
            rejected(paymentId, "El pago no está aplicado", actorId, corr);
            throw new PaymentNotReversibleException();
        }
        var s = settlements.find(p.settlementId()).orElseThrow(SettlementNotFoundException::new);
        if (!s.payable()) {
            rejected(paymentId, "Liquidación cerrada o anulada", actorId, corr);
            throw new SettlementLockedException();
        }

        var created = new Reversal(UUID.randomUUID(), paymentId, reason, actorId,
            ReversalStatus.PENDIENTE, null);
        var r = writer.insert(created, corr) ? created
            : reversals.findActiveByPayment(paymentId).orElseThrow();
        return processor.process(r.id(), "API", corr);
    }
}
