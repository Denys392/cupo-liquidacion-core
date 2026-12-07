package com.denys.cupoliquidacion.adjustments_service.application.usecase;

import com.denys.cupoliquidacion.adjustments_service.application.port.input.RejectAdjustmentUseCase;
import com.denys.cupoliquidacion.adjustments_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.adjustments_service.application.port.output.AdjustmentRepositoryPort;
import com.denys.cupoliquidacion.adjustments_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.AdjustmentNotFoundException;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.InvalidDecisionException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class RejectAdjustmentService implements RejectAdjustmentUseCase {
    private final AdjustmentRepositoryPort repo;
    private final AuditPort audit;

    public RejectAdjustmentService(AdjustmentRepositoryPort repo, AuditPort audit) {
        this.repo = repo;
        this.audit = audit;
    }

    @Override
    @Transactional
    public void reject(UUID id, String reason, UUID actorId, String correlationId) {
        repo.findById(id).orElseThrow(AdjustmentNotFoundException::new);
        if (!repo.reject(id, actorId, reason)) throw new InvalidDecisionException();
        audit.record(correlationId, actorId, "REJECT_ADJUSTMENT", id, "SUCCESS", reason);
    }
}
