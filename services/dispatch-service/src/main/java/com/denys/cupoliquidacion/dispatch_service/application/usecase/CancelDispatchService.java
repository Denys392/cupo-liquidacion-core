package com.denys.cupoliquidacion.dispatch_service.application.usecase;

import com.denys.cupoliquidacion.dispatch_service.application.port.input.CancelDispatchUseCase;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.AdjustmentsPort;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.DispatchRepositoryPort;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.SettlementsPort;
import com.denys.cupoliquidacion.dispatch_service.domain.enums.DispatchStatus;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.DispatchConflictException;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.DispatchNotFoundException;
import com.denys.cupoliquidacion.dispatch_service.domain.model.Dispatch;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class CancelDispatchService implements CancelDispatchUseCase {
    private final DispatchRepositoryPort dispatches;
    private final AccountsPort accounts;
    private final SettlementsPort settlements;
    private final AdjustmentsPort adjustments;
    private final CancelIntentService intents;

    public CancelDispatchService(DispatchRepositoryPort d, AccountsPort a, SettlementsPort s,
                                 AdjustmentsPort adj, CancelIntentService i) {
        this.dispatches = d; this.accounts = a; this.settlements = s; this.adjustments = adj; this.intents = i;
    }

    private DispatchConflictException block(UUID id, UUID actor, String corr, String code, String msg) {
        intents.rejected(id, actor, corr, msg);
        return new DispatchConflictException(code, msg);
    }

    @Override
    public Dispatch cancel(UUID id, String reason, UUID actorId, String corr) {
        Dispatch d = dispatches.findById(id).orElseThrow(DispatchNotFoundException::new);
        if (d.status() == DispatchStatus.CANCELADO) return d;
        if (d.status() != DispatchStatus.CONFIRMADO)
            throw block(id, actorId, corr, "NOT_CONFIRMED", "Solo se cancela un despacho confirmado.");
        if (settlements.isSettled(d.movementId()))
            throw block(id, actorId, corr, "IN_SETTLEMENT",
                "El cargo está en una liquidación. Anúlala primero.");
        if (adjustments.hasActive(id))
            throw block(id, actorId, corr, "HAS_ADJUSTMENTS",
                "El despacho tiene ajustes pendientes o aprobados.");

        intents.mark(id, reason, actorId);
        try {
            UUID m = accounts.cancel(d.accountId(), d.total(), id, d.movementId(), "dispatch-cancel-" + id);
            return intents.complete(id, m, actorId, corr, reason);
        } catch (DispatchConflictException e) {
            intents.clear(id);
            intents.rejected(id, actorId, corr, e.getMessage());
            throw e;
        }
    }
}
