package com.denys.cupoliquidacion.settlements_service.application.usecase;

import com.denys.cupoliquidacion.settlements_service.application.port.input.GenerateBatchUseCase;
import com.denys.cupoliquidacion.settlements_service.application.port.input.GenerateSettlementUseCase;
import com.denys.cupoliquidacion.settlements_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.settlements_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.settlements_service.domain.enums.GenerationType;
import com.denys.cupoliquidacion.settlements_service.domain.exception.AccountsUnavailableException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.NothingToSettleException;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

@Service
public class AutoSettlementService implements GenerateBatchUseCase {
    private static final Logger log = LoggerFactory.getLogger(AutoSettlementService.class);
    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final int MAX_ATTEMPTS = 3;

    private final AccountsPort accounts;
    private final GenerateSettlementUseCase generate;
    private final AuditPort audit;
    private final long backoffMillis;

    public AutoSettlementService(AccountsPort accounts, GenerateSettlementUseCase generate,
                                 AuditPort audit,
                                 @Value("${settlements.auto.backoff-millis:2000}") long backoffMillis) {
        this.accounts = accounts; this.generate = generate;
        this.audit = audit; this.backoffMillis = backoffMillis;
    }

    @Override
    public Summary run(LocalDate start, UUID actorId, GenerationType type, String corr) {
        Settlement.endOf(start, LocalDate.now(LIMA));            // semana inválida: aborta todo

        String actorType = actorId == null ? "SYSTEM" : "USER";
        String source = actorId == null ? "SCHEDULER" : "API";

        List<UUID> ids;
        try {
            ids = withRetry(accounts::activeAccountIds);
        } catch (RuntimeException e) {
            audit.record(event("AUTO_SETTLEMENT_RUN", "No se pudo obtener las cuentas: " + e,
                "FALLIDO", actorId, actorType, source, corr));
            throw e;
        }

        int generated = 0, existing = 0, omitted = 0;
        List<UUID> failed = new ArrayList<>();
        for (UUID id : ids) {
            try {
                var r = withRetry(() -> generate.generate(id, start, actorId, type, corr));
                if (r.created()) generated++; else existing++;
            } catch (NothingToSettleException e) {                        // omitido
                omitted++;
                audit.record(event("AUTO_SETTLEMENT", "cuenta " + id + ": sin movimientos pendientes",
                    "OMITIDO", actorId, actorType, source, corr));
            } catch (RuntimeException e) {                                // fallido: sigue con las demás
                failed.add(id);
                log.error("No se pudo liquidar la cuenta {}: {}", id, e.toString());
                audit.record(event("AUTO_SETTLEMENT", "cuenta " + id + ": " + e,
                    "FALLIDO", actorId, actorType, source, corr));
            }
        }

        audit.record(event("AUTO_SETTLEMENT_RUN",
            "semana " + start + ": generadas=" + generated + ", existentes=" + existing
                + ", omitidas=" + omitted + ", fallidas=" + failed.size(),
            failed.isEmpty() ? "OK" : "PARCIAL", actorId, actorType, source, corr));
        return new Summary(start, generated, existing, omitted, failed.size(), failed);
    }

    private AuditPort.Event event(String action, String reason, String result,
                                  UUID actorId, String actorType, String source, String corr) {
        return new AuditPort.Event(action, null, null, null, reason, actorId, actorType,
            result, source, corr);
    }

    private <T> T withRetry(Supplier<T> action) {
        for (int attempt = 1; ; attempt++) {
            try {
                return action.get();
            } catch (AccountsUnavailableException e) {
                if (attempt >= MAX_ATTEMPTS) throw e;
                log.warn("Cuentas no responde (intento {}/{})", attempt, MAX_ATTEMPTS);
                try {
                    Thread.sleep(backoffMillis * attempt);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
    }
}
