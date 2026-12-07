package com.denys.cupoliquidacion.adjustments_service.application.usecase;

import com.denys.cupoliquidacion.adjustments_service.application.port.input.ApproveAdjustmentUseCase;
import com.denys.cupoliquidacion.adjustments_service.application.port.output.AdjustmentRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
public class RecoverAdjustmentsService {
    private static final Logger log = LoggerFactory.getLogger(RecoverAdjustmentsService.class);
    private final AdjustmentRepositoryPort repo;
    private final ApproveAdjustmentUseCase approve;

    public RecoverAdjustmentsService(AdjustmentRepositoryPort repo, ApproveAdjustmentUseCase approve) {
        this.repo = repo; this.approve = approve;
    }

    public int recover() {
        int done = 0;
        for (UUID id : repo.findStuck(Duration.ofMinutes(2))) {
            try {
                var intent = repo.findIntent(id).orElseThrow();
                approve.approve(id, intent.reason(), intent.by(), UUID.randomUUID().toString());
                done++;
                log.info("Solicitud {} recuperada", id);
            } catch (RuntimeException e) {
                log.warn("No se pudo recuperar la solicitud {}: {}", id, e.toString());
            }
        }
        return done;
    }
}
