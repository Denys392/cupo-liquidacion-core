package com.denys.cupoliquidacion.settlements_service.application.usecase;

import com.denys.cupoliquidacion.settlements_service.application.port.input.AnnulSettlementUseCase;
import com.denys.cupoliquidacion.settlements_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.settlements_service.application.port.output.SettlementRepositoryPort;
import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.exception.HasPaymentsException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.InvalidStateException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.SettlementNotFoundException;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AnnulSettlementService implements AnnulSettlementUseCase {
    private final SettlementRepositoryPort repo;
    private final AuditPort audit;

    public AnnulSettlementService(SettlementRepositoryPort repo, AuditPort audit) {
        this.repo = repo; this.audit = audit;
    }

    private void rejected(UUID id, String state, String why, UUID actor, String corr) {
        audit.recordRejected(new AuditPort.Event("ANNUL_SETTLEMENT", id, state, state, why,
            actor, "USER", "RECHAZADO", "API", corr));
    }

    @Override
    @Transactional
    public Settlement annul(UUID id, String reason, UUID actorId, String correlationId) {
        var s = repo.findById(id).orElseThrow(SettlementNotFoundException::new);
        String before = s.status().name();
        if (s.status() == OperationalStatus.CERRADA || s.status() == OperationalStatus.ANULADA) {
            rejected(id, before, "Estado no permite anular", actorId, correlationId);
            throw new InvalidStateException();
        }
        if (s.paidAmount().signum() > 0) {
            rejected(id, before, "Tiene pagos aplicados", actorId, correlationId);       // RN-043
            throw new HasPaymentsException();
        }
        if (!repo.annul(id, reason)) throw new InvalidStateException();
        audit.record(new AuditPort.Event("ANNUL_SETTLEMENT", id, before, "ANULADA", reason,
            actorId, "USER", "OK", "API", correlationId));                           // RN-042
        return repo.findById(id).orElseThrow();
    }
}
