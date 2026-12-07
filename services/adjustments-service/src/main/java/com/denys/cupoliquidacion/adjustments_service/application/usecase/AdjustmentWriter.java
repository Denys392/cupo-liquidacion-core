package com.denys.cupoliquidacion.adjustments_service.application.usecase;

import com.denys.cupoliquidacion.adjustments_service.application.port.output.AdjustmentRepositoryPort;
import com.denys.cupoliquidacion.adjustments_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.QuantityExceededException;
import com.denys.cupoliquidacion.adjustments_service.domain.model.Adjustment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Service
public class AdjustmentWriter {
    private final AdjustmentRepositoryPort repo;
    private final AuditPort audit;
    public AdjustmentWriter(AdjustmentRepositoryPort repo, AuditPort audit) {
        this.repo = repo; this.audit = audit;
    }

    @Transactional
    public Adjustment save(Adjustment a, Map<UUID, BigDecimal> dispatched, String correlationId) {
        repo.lockDispatch(a.dispatchId());
        for (var i : a.items()) {
            BigDecimal available = dispatched.get(i.dispatchItemId())
                .subtract(repo.reservedQuantity(i.dispatchItemId()));
            if (i.quantity().compareTo(available) > 0) throw new QuantityExceededException();
        }
        repo.create(a);
        audit.record(correlationId, a.requestedBy(), "CREATE_ADJUSTMENT", a.id(), "SUCCESS", null);
        return a;
    }
}
