package com.denys.cupoliquidacion.accounts_service.application.usecase;

import com.denys.cupoliquidacion.accounts_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.accounts_service.application.port.output.LedgerPort;
import com.denys.cupoliquidacion.accounts_service.domain.exception.AccountNotFoundException;
import com.denys.cupoliquidacion.accounts_service.domain.exception.ExcessiveCreditException;
import com.denys.cupoliquidacion.accounts_service.domain.exception.IdempotencyConflictException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class CreditService {
    private final LedgerPort ledger;
    private final AuditPort audit;

    public CreditService(LedgerPort ledger, AuditPort audit) {
        this.ledger = ledger;
        this.audit = audit;
    }

    @Transactional(noRollbackFor = ExcessiveCreditException.class)
    public UUID credit(UUID accountId, BigDecimal amount, UUID sourceId, String key,
                       String type, String sourceService, String sourceType, String action,
                       UUID actorId, String correlationId) {
        BigDecimal debt = ledger.lockDebt(accountId).orElseThrow(AccountNotFoundException::new);

        var previous = ledger.findByKey(key);
        if (previous.isPresent()) {
            var p = previous.get();
            if (!p.accountId().equals(accountId) || p.amount().compareTo(amount) != 0
                || !p.sourceId().equals(sourceId)) {
                throw new IdempotencyConflictException();
            }
            return p.id();
        }

        if (amount.compareTo(debt) > 0) {
            audit.movement(correlationId, actorId, accountId, action,
                "El importe supera la deuda", false);
            throw new ExcessiveCreditException();
        }

        UUID id = UUID.randomUUID();
        ledger.addMovement(new LedgerPort.Entry(id, accountId, amount, sourceId), key,
            type, "CREDIT", sourceService, sourceType);
        audit.movement(correlationId, actorId, accountId, action, null, true);
        return id;
    }
}
