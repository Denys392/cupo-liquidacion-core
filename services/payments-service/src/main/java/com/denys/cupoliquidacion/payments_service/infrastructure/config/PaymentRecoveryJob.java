package com.denys.cupoliquidacion.payments_service.infrastructure.config;

import com.denys.cupoliquidacion.payments_service.application.usecase.RecoverPaymentsService;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class PaymentRecoveryJob {
    private final RecoverPaymentsService service;
    public PaymentRecoveryJob(RecoverPaymentsService service) { this.service = service; }

    @Scheduled(fixedDelay = 60000)
    public void run() {
        MDC.put("correlationId", UUID.randomUUID().toString());
        try { service.recover(); } finally { MDC.remove("correlationId"); }
    }
}
