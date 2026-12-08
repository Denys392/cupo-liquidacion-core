package com.denys.cupoliquidacion.payments_service.application.usecase;

import com.denys.cupoliquidacion.payments_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.PaymentRepositoryPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.SettlementsPort;
import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentStatus;
import com.denys.cupoliquidacion.payments_service.domain.exception.CreditRejectedException;
import com.denys.cupoliquidacion.payments_service.domain.exception.PaymentExceedsBalanceException;
import com.denys.cupoliquidacion.payments_service.domain.exception.PaymentNotFoundException;
import com.denys.cupoliquidacion.payments_service.domain.exception.SettlementRejectedException;
import com.denys.cupoliquidacion.payments_service.domain.model.Payment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class PaymentProcessor {
    private static final Logger log = LoggerFactory.getLogger(PaymentProcessor.class);
    private final PaymentRepositoryPort repo;
    private final SettlementsPort settlements;
    private final AccountsPort accounts;
    private final PaymentWriter writer;

    public PaymentProcessor(PaymentRepositoryPort repo, SettlementsPort settlements,
                            AccountsPort accounts, PaymentWriter writer) {
        this.repo = repo; this.settlements = settlements;
        this.accounts = accounts; this.writer = writer;
    }

    public Payment process(UUID paymentId, String source, String corr) {
        var p = repo.findById(paymentId).orElseThrow(PaymentNotFoundException::new);
        if (p.status() != PaymentStatus.PENDIENTE) return p;

        try {
            settlements.apply(p.settlementId(), p.id(), p.amount());
        } catch (SettlementRejectedException e) {
            writer.reject(p, "La liquidación no aceptó el pago", source, corr);
            throw new PaymentExceedsBalanceException();
        }

        UUID movementId;
        try {
            movementId = accounts.credit(p.accountId(), p.amount(), p.id(), "payment-" + p.id());
        } catch (CreditRejectedException e) {
            try {
                settlements.reverse(p.settlementId(), p.id());
            } catch (SettlementRejectedException ex) {
                log.error("Pago {} rechazado por cuentas y no se pudo liberar la liquidación {}: revisar a mano",
                    p.id(), p.settlementId());
            }
            writer.reject(p, "La cuenta rechazó el abono: supera la deuda", source, corr);
            throw e;
        }

        writer.complete(p, movementId, source, corr);
        return repo.findById(paymentId).orElseThrow();
    }
}
