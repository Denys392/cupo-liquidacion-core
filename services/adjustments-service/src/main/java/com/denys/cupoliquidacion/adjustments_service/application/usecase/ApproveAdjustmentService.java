package com.denys.cupoliquidacion.adjustments_service.application.usecase;

import com.denys.cupoliquidacion.adjustments_service.application.port.input.ApproveAdjustmentUseCase;
import com.denys.cupoliquidacion.adjustments_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.adjustments_service.application.port.output.AdjustmentRepositoryPort;
import com.denys.cupoliquidacion.adjustments_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentStatus;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.AdjustmentNotFoundException;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.CreditRejectedException;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.InvalidDecisionException;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.SelfApprovalException;
import com.denys.cupoliquidacion.adjustments_service.domain.model.Adjustment;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ApproveAdjustmentService implements ApproveAdjustmentUseCase {
    private final AdjustmentRepositoryPort repo;
    private final AccountsPort accounts;
    private final AuditPort audit;

    public ApproveAdjustmentService(AdjustmentRepositoryPort repo, AccountsPort accounts, AuditPort audit) {
        this.repo = repo;
        this.accounts = accounts;
        this.audit = audit;
    }

    @Override
    public Adjustment approve(UUID id, String reason, UUID actorId, String correlationId) {
        Adjustment a = repo.findById(id).orElseThrow(AdjustmentNotFoundException::new);
        if (a.status() == AdjustmentStatus.APROBADA) return a;                  // RN-025
        if (a.status() != AdjustmentStatus.PENDIENTE) throw new InvalidDecisionException();
        if (a.requestedBy().equals(actorId)) {                                   // separación de funciones
            audit.record(correlationId, actorId, "APPROVE_ADJUSTMENT", id, "REJECTED", "Autoaprobación");
            throw new SelfApprovalException();
        }
        if (!repo.markApproveRequested(id, actorId, reason)) throw new InvalidDecisionException();

        try {
            UUID movementId = accounts.credit(a.accountId(), a.total(), id, "adjustment-" + id);
            repo.complete(id, movementId);
            audit.record(correlationId, actorId, "APPROVE_ADJUSTMENT", id, "SUCCESS", reason);
            return repo.findById(id).orElseThrow();
        } catch (CreditRejectedException e) {
            repo.clearApproveRequested(id);
            audit.record(correlationId, actorId, "APPROVE_ADJUSTMENT", id, "REJECTED",
                "El importe supera la deuda");
            throw e;
        }
    }
}
