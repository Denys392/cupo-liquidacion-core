package com.denys.cupoliquidacion.settlements_service.application.usecase;

import com.denys.cupoliquidacion.settlements_service.application.port.input.ApplyPaymentUseCase;
import com.denys.cupoliquidacion.settlements_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.settlements_service.application.port.output.SettlementRepositoryPort;
import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.exception.IdempotencyConflictException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.InvalidStateException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.PaymentExceedsBalanceException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.SettlementNotFoundException;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class ApplyPaymentService implements ApplyPaymentUseCase {
    private final SettlementRepositoryPort repo;
    private final AuditPort audit;

    public ApplyPaymentService(SettlementRepositoryPort repo, AuditPort audit) {
        this.repo = repo; this.audit = audit;
    }

    private void rejected(UUID id, String state, String why, UUID paymentId, String corr) {
        audit.recordRejected(new AuditPort.Event("APPLY_PAYMENT", id, state, state,
            why + " (pago " + paymentId + ")", null, "SERVICE", "RECHAZADO", "API", corr));
    }

    @Override
    @Transactional
    public Settlement apply(UUID id, UUID paymentId, BigDecimal amount, String correlationId) {
        var s = repo.findById(id).orElseThrow(SettlementNotFoundException::new);

        var previous = repo.findPayment(paymentId);
        if (previous.isPresent()) {
            var p = previous.get();
            if (p.reversed() || !p.settlementId().equals(id) || p.amount().compareTo(amount) != 0) {
                throw new IdempotencyConflictException();
            }
            return s;
        }

        String before = s.paymentStatus().name();
        if (s.status() != OperationalStatus.ABIERTA && s.status() != OperationalStatus.EN_REVISION) {
            rejected(id, before, "Estado no permite pagos", paymentId, correlationId);
            throw new InvalidStateException();
        }
        if (amount.compareTo(s.outstandingAmount()) > 0) {
            rejected(id, before, "El importe supera el saldo", paymentId, correlationId);
            throw new PaymentExceedsBalanceException();
        }

        if (!repo.registerPayment(paymentId, id, amount))
            return repo.findById(id).orElseThrow();
        if (!repo.applyPayment(id, amount)) {
            rejected(id, before, "El importe supera el saldo", paymentId, correlationId);
            throw new PaymentExceedsBalanceException();
        }

        var updated = repo.findById(id).orElseThrow();
        audit.record(new AuditPort.Event("APPLY_PAYMENT", id, before, updated.paymentStatus().name(),
            "pago " + paymentId + " por " + amount, null, "SERVICE", "OK", "API", correlationId));
        return updated;
    }
}
