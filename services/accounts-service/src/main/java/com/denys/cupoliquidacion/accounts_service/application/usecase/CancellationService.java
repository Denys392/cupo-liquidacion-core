package com.denys.cupoliquidacion.accounts_service.application.usecase;

import com.denys.cupoliquidacion.accounts_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.accounts_service.application.port.output.LedgerPort;
import com.denys.cupoliquidacion.accounts_service.domain.exception.AccountNotFoundException;
import com.denys.cupoliquidacion.accounts_service.domain.exception.ExcessiveCreditException;
import com.denys.cupoliquidacion.accounts_service.domain.exception.IdempotencyConflictException;
import com.denys.cupoliquidacion.accounts_service.domain.exception.InvalidReversalException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class CancellationService {
    private final LedgerPort ledger;
    private final AuditPort audit;
    public CancellationService(LedgerPort l, AuditPort a) { this.ledger = l; this.audit = a; }

    @Transactional(noRollbackFor = {InvalidReversalException.class, ExcessiveCreditException.class})
    public UUID cancel(UUID accountId, BigDecimal amount, UUID dispatchId, UUID originalId,
                       String key, String corr) {
        BigDecimal debt = ledger.lockDebt(accountId).orElseThrow(AccountNotFoundException::new);

        var previous = ledger.findByKey(key);
        if (previous.isPresent()) {
            var p = previous.get();
            if (!p.accountId().equals(accountId) || p.amount().compareTo(amount) != 0
                || !p.sourceId().equals(dispatchId)) throw new IdempotencyConflictException();
            return p.id();
        }

        var o = ledger.findOriginal(originalId).orElse(null);
        if (o == null || !o.accountId().equals(accountId) || !"DISPATCH_CHARGE".equals(o.movementType())
            || o.amount().compareTo(amount) != 0 || o.reversed()) {
            audit.movement(corr, null, accountId, "CANCEL_DISPATCH", "Cancelación no permitida", false);
            throw new InvalidReversalException();
        }
        if (amount.compareTo(debt) > 0) {
            audit.movement(corr, null, accountId, "CANCEL_DISPATCH", "El importe supera la deuda", false);
            throw new ExcessiveCreditException();
        }
        UUID id = UUID.randomUUID();
        ledger.addCancellation(new LedgerPort.Entry(id, accountId, amount, dispatchId), key, originalId);
        audit.movement(corr, null, accountId, "CANCEL_DISPATCH", null, true);
        return id;
    }
}
