package com.denys.cupoliquidacion.settlements_service.application.usecase;

import com.denys.cupoliquidacion.settlements_service.application.port.input.ReopenSettlementUseCase;
import com.denys.cupoliquidacion.settlements_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.settlements_service.application.port.output.SettlementRepositoryPort;
import com.denys.cupoliquidacion.settlements_service.domain.exception.InvalidStateException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.SettlementNotFoundException;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ReopenSettlementService implements ReopenSettlementUseCase {
    private final SettlementRepositoryPort repo;
    private final AuditPort audit;

    public ReopenSettlementService(SettlementRepositoryPort repo, AuditPort audit) {
        this.repo = repo; this.audit = audit;
    }

    @Override
    @Transactional
    public Settlement reopen(UUID id, String reason, UUID actorId, String correlationId) {
        var s = repo.findById(id).orElseThrow(SettlementNotFoundException::new);
        String before = s.status().name();
        if (!repo.reopen(id)) {
            audit.recordRejected(new AuditPort.Event("REOPEN_SETTLEMENT", id, before, before,
                "Solo se reabre una liquidación CERRADA", actorId, "USER", "RECHAZADO", "API", correlationId));
            throw new InvalidStateException();
        }
        audit.record(new AuditPort.Event("REOPEN_SETTLEMENT", id, before, "ABIERTA", reason,
            actorId, "USER", "OK", "API", correlationId));
        return repo.findById(id).orElseThrow();
    }
}
