package com.denys.cupoliquidacion.settlements_service.infrastructure.config;

import com.denys.cupoliquidacion.settlements_service.application.port.input.GenerateBatchUseCase;
import com.denys.cupoliquidacion.settlements_service.domain.enums.GenerationType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.UUID;

@Component
public class AutoSettlementJob {
    private static final Logger log = LoggerFactory.getLogger(AutoSettlementJob.class);
    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private final GenerateBatchUseCase batch;

    public AutoSettlementJob(GenerateBatchUseCase batch) { this.batch = batch; }

    @Scheduled(cron = "${settlements.auto.cron:0 10 0 * * MON}", zone = "America/Lima")
    public void run() {
        String corr = UUID.randomUUID().toString();
        MDC.put("correlationId", corr);
        try {
            LocalDate lastMonday = LocalDate.now(LIMA)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1);
            var s = batch.run(lastMonday, null, GenerationType.AUTOMATICA, corr);
            log.info("Liquidación automática {}: generadas={}, existentes={}, omitidas={}, fallidas={}",
                s.periodStart(), s.generated(), s.existing(), s.omitted(), s.failed());
        } catch (RuntimeException e) {
            log.error("La liquidación automática falló", e);
        } finally {
            MDC.remove("correlationId");
        }
    }
}
