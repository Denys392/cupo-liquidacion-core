package com.denys.cupoliquidacion.adjustments_service.infrastructure.config;

import com.denys.cupoliquidacion.adjustments_service.application.usecase.RecoverAdjustmentsService;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class AdjustmentRecoveryJob {
    private final RecoverAdjustmentsService service;
    public AdjustmentRecoveryJob(RecoverAdjustmentsService service) { this.service = service; }

    @Scheduled(fixedDelay = 60000)
    public void run() {
        MDC.put("correlationId", UUID.randomUUID().toString());
        try { service.recover(); } finally { MDC.remove("correlationId"); }
    }
}
