package com.denys.cupoliquidacion.dispatch_service.application.usecase;

import com.denys.cupoliquidacion.dispatch_service.application.port.input.ConfirmDispatchUseCase;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.DispatchRepositoryPort;
import com.denys.cupoliquidacion.dispatch_service.domain.enums.DispatchStatus;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.CreditRejectedException;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.DispatchConflictException;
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
    private final ConfirmIntentService intents;

    public ConfirmDispatchService(DispatchRepositoryPort d, AccountsPort a,
                                  AuditPort au, ConfirmIntentService intents) {
        this.dispatches = d; this.accounts = a; this.audit = au; this.intents = intents;
    }

    @Override
    public Dispatch confirm(UUID id, UUID actorId, String correlationId) {
        Dispatch d = dispatches.findById(id).orElseThrow(DispatchNotFoundException::new);
        if (d.status() == DispatchStatus.CONFIRMADO) return d;
        if (d.status() == DispatchStatus.CANCELADO)
            throw new DispatchConflictException("DISPATCH_CANCELLED", "El despacho está cancelado.");

        intents.markConfirmRequested(id);

        try {
            UUID movementId = accounts.charge(d.accountId(), d.total(), d.id(),
                "dispatch-" + d.id());            // sin bloqueos abiertos
            return intents.complete(id, movementId, actorId, correlationId);
        } catch (CreditRejectedException e) {
            intents.reject(id, actorId, correlationId);
            throw e;
        }
    }
}
