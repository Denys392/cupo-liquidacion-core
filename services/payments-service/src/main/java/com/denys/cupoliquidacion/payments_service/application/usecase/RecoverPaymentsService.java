package com.denys.cupoliquidacion.payments_service.application.usecase;

import com.denys.cupoliquidacion.payments_service.application.port.output.PaymentRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
public class RecoverPaymentsService {
    private static final Logger log = LoggerFactory.getLogger(RecoverPaymentsService.class);
    private final PaymentRepositoryPort repo;
    private final PaymentProcessor processor;

    public RecoverPaymentsService(PaymentRepositoryPort repo, PaymentProcessor processor) {
        this.repo = repo; this.processor = processor;
    }

    public int recover() {
        int done = 0;
        for (UUID id : repo.findStuck(Duration.ofMinutes(2))) {
            try {
                processor.process(id, "SCHEDULER", MDC.get("correlationId"));
                done++;
                log.info("Pago {} recuperado", id);
            } catch (RuntimeException e) {
                log.warn("No se pudo recuperar el pago {}: {}", id, e.toString());
            }
        }
        return done;
    }
}

