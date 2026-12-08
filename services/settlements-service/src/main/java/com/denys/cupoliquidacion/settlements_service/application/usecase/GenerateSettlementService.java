package com.denys.cupoliquidacion.settlements_service.application.usecase;

import com.denys.cupoliquidacion.settlements_service.application.port.input.GenerateSettlementUseCase;
import com.denys.cupoliquidacion.settlements_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.settlements_service.application.port.output.SettlementRepositoryPort;
import com.denys.cupoliquidacion.settlements_service.domain.enums.GenerationType;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

@Service
public class GenerateSettlementService implements GenerateSettlementUseCase {
    static final ZoneId LIMA = ZoneId.of("America/Lima");
    private final SettlementRepositoryPort repo;
    private final AccountsPort accounts;
    private final SettlementWriter writer;

    public GenerateSettlementService(SettlementRepositoryPort repo, AccountsPort accounts,
                                     SettlementWriter writer) {
        this.repo = repo; this.accounts = accounts; this.writer = writer;
    }

    @Override
    public Result generate(UUID accountId, LocalDate start, UUID actorId,
                           GenerationType type, String correlationId) {
        LocalDate end = Settlement.endOf(start, LocalDate.now(LIMA));

        var existing = repo.findActive(accountId, start, end);       // RN-034
        if (existing.isPresent()) return new Result(existing.get(), false);

        Instant from = start.atStartOfDay(LIMA).toInstant();
        Instant to = end.plusDays(1).atStartOfDay(LIMA).toInstant();
        var lines = accounts.movements(accountId, from, to);          // HTTP, sin locks
        return writer.save(accountId, start, end, lines, actorId, type, correlationId);
    }
}
