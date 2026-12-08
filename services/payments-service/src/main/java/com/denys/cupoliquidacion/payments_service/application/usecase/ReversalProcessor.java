package com.denys.cupoliquidacion.payments_service.application.usecase;

import com.denys.cupoliquidacion.payments_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.PaymentRepositoryPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.ReversalRepositoryPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.SettlementsPort;
import com.denys.cupoliquidacion.payments_service.domain.enums.ReversalStatus;
import com.denys.cupoliquidacion.payments_service.domain.exception.PaymentNotFoundException;
import com.denys.cupoliquidacion.payments_service.domain.exception.ReversalRejectedException;
import com.denys.cupoliquidacion.payments_service.domain.exception.SettlementLockedException;
import com.denys.cupoliquidacion.payments_service.domain.exception.SettlementRejectedException;
import com.denys.cupoliquidacion.payments_service.domain.model.Reversal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ReversalProcessor {
    private static final Logger log = LoggerFactory.getLogger(ReversalProcessor.class);
    private final ReversalRepositoryPort reversals;
    private final PaymentRepositoryPort payments;
    private final SettlementsPort settlements;
    private final AccountsPort accounts;
    private final ReversalWriter writer;

    public ReversalProcessor(ReversalRepositoryPort reversals, PaymentRepositoryPort payments,
                             SettlementsPort settlements, AccountsPort accounts, ReversalWriter writer) {
        this.reversals = reversals; this.payments = payments; this.settlements = settlements;
        this.accounts = accounts; this.writer = writer;
    }

    public Reversal process(UUID reversalId, String source, String corr) {
        var r = reversals.findById(reversalId).orElseThrow(PaymentNotFoundException::new);
        if (r.status() != ReversalStatus.PENDIENTE) return r;
        var p = payments.findById(r.paymentId()).orElseThrow(PaymentNotFoundException::new);

        try {
            settlements.reverse(p.settlementId(), p.id());
        } catch (SettlementRejectedException e) {
            writer.reject(r, "La liquidación está cerrada o anulada", source, corr);
            throw new SettlementLockedException();
        }

        UUID movementId;
        try {
            movementId = accounts.reverse(p.accountId(), p.amount(), r.id(), p.ledgerEntryId(),
                "reversal-" + r.id());
        } catch (ReversalRejectedException e) {
            log.error("Reversión {} liberó la liquidación {} pero cuentas la rechazó: revisar a mano",
                r.id(), p.settlementId());
            throw e;
        }

        writer.complete(r, movementId, source, corr);
        return reversals.findById(reversalId).orElseThrow();
    }
}
