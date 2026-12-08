package com.denys.cupoliquidacion.payments_service.application.usecase;

import com.denys.cupoliquidacion.payments_service.application.port.input.RegisterPaymentUseCase;
import com.denys.cupoliquidacion.payments_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.PaymentRepositoryPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.SettlementsPort;
import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentStatus;
import com.denys.cupoliquidacion.payments_service.domain.exception.*;
import com.denys.cupoliquidacion.payments_service.domain.model.Payment;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;

@Service
public class RegisterPaymentService implements RegisterPaymentUseCase {
    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private final PaymentRepositoryPort repo;
    private final SettlementsPort settlements;
    private final PaymentWriter writer;
    private final PaymentProcessor processor;
    private final AuditPort audit;

    public RegisterPaymentService(PaymentRepositoryPort repo, SettlementsPort settlements,
                                  PaymentWriter writer, PaymentProcessor processor, AuditPort audit) {
        this.repo = repo; this.settlements = settlements; this.writer = writer;
        this.processor = processor; this.audit = audit;
    }

    private void rejected(Command c, String why) {
        audit.recordRejected(new AuditPort.Event("REGISTER_PAYMENT", null, null, null,
            why + " (liquidación " + c.settlementId() + ")", c.actorId(), "USER",
            "RECHAZADO", "API", c.correlationId()));
    }

    @Override
    public Payment register(Command c) {
        var existing = repo.findByKey(c.idempotencyKey());
        Payment p;
        if (existing.isPresent()) {
            p = existing.get();
            if (!p.settlementId().equals(c.settlementId()) || p.amount().compareTo(c.amount()) != 0)
                throw new IdempotencyConflictException();
            if (p.status() == PaymentStatus.RECHAZADO) throw new PaymentRejectedException();
            if (p.status() == PaymentStatus.APLICADO) return p;
        } else {
            LocalDate today = LocalDate.now(LIMA);
            LocalDate date = c.paymentDate() == null ? today : c.paymentDate();
            if (date.isAfter(today)) throw new IllegalArgumentException("La fecha no puede ser futura");

            var s = settlements.find(c.settlementId()).orElseThrow(SettlementNotFoundException::new);
            if (!s.payable()) {
                rejected(c, "La liquidación no admite pagos");
                throw new SettlementNotPayableException();
            }
            if (c.amount().compareTo(s.outstanding()) > 0) {
                rejected(c, "El importe supera el saldo pendiente");
                throw new PaymentExceedsBalanceException();
            }
            var created = Payment.create(c.settlementId(), s.accountId(), c.amount(), date,
                c.method(), c.reference(), c.actorId(), c.idempotencyKey());
            p = writer.insert(created, c.correlationId())
                ? created
                : repo.findByKey(c.idempotencyKey()).orElseThrow();
        }
        return processor.process(p.id(), "API", c.correlationId());
    }
}
