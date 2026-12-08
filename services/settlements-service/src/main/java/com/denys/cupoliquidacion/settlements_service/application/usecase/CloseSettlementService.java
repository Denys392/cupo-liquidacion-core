package com.denys.cupoliquidacion.settlements_service.application.usecase;

import com.denys.cupoliquidacion.settlements_service.application.port.input.CloseSettlementUseCase;
import com.denys.cupoliquidacion.settlements_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.settlements_service.application.port.output.SettlementRepositoryPort;
import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.exception.InvalidStateException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.NotClosableException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.SettlementNotFoundException;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CloseSettlementService implements CloseSettlementUseCase {
    private final SettlementRepositoryPort repo;
    private final AuditPort audit;

    public CloseSettlementService(SettlementRepositoryPort repo, AuditPort audit) {
        this.repo = repo; this.audit = audit;
    }

    private void rejected(UUID id, String state, String why, UUID actor, String corr) {
        audit.recordRejected(new AuditPort.Event("CLOSE_SETTLEMENT", id, state, state, why,
            actor, "USER", "RECHAZADO", "API", corr));
    }

    @Override
    @Transactional
    public Settlement close(UUID id, UUID actorId, String correlationId) {
        var s = repo.findById(id).orElseThrow(SettlementNotFoundException::new);
        String before = s.status().name();
        if (s.status() == OperationalStatus.CERRADA || s.status() == OperationalStatus.ANULADA) {
            rejected(id, before, "Estado no permite cierre", actorId, correlationId);   // RN-037
            throw new InvalidStateException();
        }
        if (s.outstandingAmount().signum() > 0) {
            rejected(id, before, "Saldo pendiente", actorId, correlationId);            // RN-039
            throw new NotClosableException();
        }
        if (!repo.close(id, actorId)) throw new InvalidStateException();
        audit.record(new AuditPort.Event("CLOSE_SETTLEMENT", id, before, "CERRADA", null,
            actorId, "USER", "OK", "API", correlationId));                           // RN-041
        return repo.findById(id).orElseThrow();
    }
}
