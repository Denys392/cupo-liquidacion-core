package com.denys.cupoliquidacion.accounts_service.application.usecase;

import com.denys.cupoliquidacion.accounts_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.accounts_service.application.port.output.LedgerPort;
import com.denys.cupoliquidacion.accounts_service.domain.exception.AccountNotFoundException;
import com.denys.cupoliquidacion.accounts_service.domain.exception.IdempotencyConflictException;
import com.denys.cupoliquidacion.accounts_service.domain.exception.InsufficientCreditException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class ChargeService {
    private final LedgerPort ledger;
    private final AuditPort audit;

    public ChargeService(LedgerPort ledger, AuditPort audit) {
        this.ledger = ledger;
        this.audit = audit;
    }

    @Transactional(noRollbackFor = InsufficientCreditException.class)
    public UUID charge(UUID accountId, BigDecimal amount, UUID sourceId, String key,
                       UUID actorId, String correlationId) {
        BigDecimal available = ledger.lockAvailableCredit(accountId)
            .orElseThrow(AccountNotFoundException::new);

        var previous = ledger.findByKey(key);
        if (previous.isPresent()) {
            var p = previous.get();
            if (!p.accountId().equals(accountId) || p.amount().compareTo(amount) != 0
                || !p.sourceId().equals(sourceId)) {
                throw new IdempotencyConflictException();
            }
            return p.id();
        }

        if (amount.compareTo(available) > 0) {
            audit.charge(correlationId, actorId, accountId, false);
            throw new InsufficientCreditException();
        }

        UUID id = UUID.randomUUID();
        ledger.addMovement(new LedgerPort.Entry(id, accountId, amount, sourceId), key, "DISPATCH_CHARGE", "DEBIT", "dispatch-service", "Dispatch");
        audit.movement(correlationId, actorId, accountId, "REGISTER_CHARGE", null, true);
        return id;
    }
}
