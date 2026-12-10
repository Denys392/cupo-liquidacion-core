package com.denys.cupoliquidacion.settlements_service.application.usecase;

import com.denys.cupoliquidacion.settlements_service.application.port.input.SubmitReviewUseCase;
import com.denys.cupoliquidacion.settlements_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.settlements_service.application.port.output.SettlementRepositoryPort;
import com.denys.cupoliquidacion.settlements_service.domain.exception.InvalidStateException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.SettlementNotFoundException;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class SubmitReviewService implements SubmitReviewUseCase {
    private final SettlementRepositoryPort repo;
    private final AuditPort audit;

    public SubmitReviewService(SettlementRepositoryPort repo, AuditPort audit) {
        this.repo = repo; this.audit = audit;
    }

    @Override
    @Transactional
    public Settlement submit(UUID id, UUID actorId, String correlationId) {
        var s = repo.findById(id).orElseThrow(SettlementNotFoundException::new);
        String before = s.status().name();
        if (!repo.submitReview(id)) {
            audit.recordRejected(new AuditPort.Event("SUBMIT_REVIEW", id, before, before,
                "Estado no permite enviar a revisión", actorId, "USER", "RECHAZADO", "API", correlationId));
            throw new InvalidStateException();
        }
        audit.record(new AuditPort.Event("SUBMIT_REVIEW", id, before, "EN_REVISION", null,
            actorId, "USER", "OK", "API", correlationId));
        return repo.findById(id).orElseThrow();
    }
}
