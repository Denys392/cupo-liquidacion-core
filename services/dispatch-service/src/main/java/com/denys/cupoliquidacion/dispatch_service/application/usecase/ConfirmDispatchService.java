package com.denys.cupoliquidacion.dispatch_service.application.usecase;

import com.denys.cupoliquidacion.dispatch_service.application.port.input.ConfirmDispatchUseCase;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.DispatchRepositoryPort;
import com.denys.cupoliquidacion.dispatch_service.domain.enums.DispatchStatus;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.CreditRejectedException;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.DispatchNotFoundException;
import com.denys.cupoliquidacion.dispatch_service.domain.model.Dispatch;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ConfirmDispatchService implements ConfirmDispatchUseCase {
    private final DispatchRepositoryPort dispatches;
    private final AccountsPort accounts;
    private final AuditPort audit;

    public ConfirmDispatchService(DispatchRepositoryPort d, AccountsPort a, AuditPort au) {
        this.dispatches = d; this.accounts = a; this.audit = au;
    }

    @Override
    @Transactional(noRollbackFor = CreditRejectedException.class)
    public Dispatch confirm(UUID id, UUID actorId, String correlationId) {
        Dispatch d = dispatches.findByIdForUpdate(id).orElseThrow(DispatchNotFoundException::new);
        if (d.status() == DispatchStatus.CONFIRMADO) return d;   // RN-017

        try {
            UUID movementId = accounts.charge(d.accountId(), d.total(), d.id(),
                "dispatch-" + d.id());
            dispatches.markConfirmed(d.id(), movementId);
            audit.record(correlationId, actorId, "CONFIRM_DISPATCH", d.id(), "SUCCESS", null);
            return d.confirmed(movementId);
        } catch (CreditRejectedException e) {
            audit.record(correlationId, actorId, "CONFIRM_DISPATCH", d.id(),
                "REJECTED", "Cupo insuficiente");
            throw e;
        }
    }
}
