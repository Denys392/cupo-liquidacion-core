package com.denys.cupoliquidacion.dispatch_service.infrastructure.config;

import com.denys.cupoliquidacion.dispatch_service.application.usecase.RecoverDispatchesService;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class DispatchRecoveryJob {
    private final RecoverDispatchesService service;

    public DispatchRecoveryJob(RecoverDispatchesService service) {
        this.service = service;
    }

    @Scheduled(fixedDelay = 60000)
    public void run() {
        String corrId = UUID.randomUUID().toString();
        MDC.put("correlationId", corrId);
        try {
            service.recover();
        } finally {
            MDC.remove("correlationId");
        }
    }
}
