package com.denys.cupoliquidacion.accounts_service.application.usecase;

import com.denys.cupoliquidacion.accounts_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.accounts_service.application.port.output.LedgerPort;
import com.denys.cupoliquidacion.accounts_service.domain.exception.AccountNotFoundException;
import com.denys.cupoliquidacion.accounts_service.domain.exception.IdempotencyConflictException;
import com.denys.cupoliquidacion.accounts_service.domain.exception.InvalidReversalException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class ReversalService {
    private final LedgerPort ledger;
    private final AuditPort audit;

    public ReversalService(LedgerPort ledger, AuditPort audit) {
        this.ledger = ledger; this.audit = audit;
    }

    @Transactional(noRollbackFor = InvalidReversalException.class)
    public UUID reverse(UUID accountId, BigDecimal amount, UUID reversalId, UUID originalId,
                        String key, String correlationId) {
        ledger.lockDebt(accountId).orElseThrow(AccountNotFoundException::new);

        var previous = ledger.findByKey(key);
        if (previous.isPresent()) {                                   // idempotencia
            var p = previous.get();
            if (!p.accountId().equals(accountId) || p.amount().compareTo(amount) != 0
                || !p.sourceId().equals(reversalId)) {
                throw new IdempotencyConflictException();
            }
            return p.id();
        }

        var o = ledger.findOriginal(originalId).orElse(null);
        if (o == null || !o.accountId().equals(accountId) || !"PAYMENT".equals(o.movementType())
            || o.amount().compareTo(amount) != 0 || o.reversed()) {
            audit.movement(correlationId, null, accountId, "REVERSE_PAYMENT",
                "Reversión no permitida", false);
            throw new InvalidReversalException();
        }

        UUID id = UUID.randomUUID();
        ledger.addReversal(new LedgerPort.Entry(id, accountId, amount, reversalId), key, originalId);
        audit.movement(correlationId, null, accountId, "REVERSE_PAYMENT", null, true);
        return id;
    }
}
