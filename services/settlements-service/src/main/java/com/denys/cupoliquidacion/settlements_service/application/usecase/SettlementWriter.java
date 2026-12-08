package com.denys.cupoliquidacion.settlements_service.application.usecase;

import com.denys.cupoliquidacion.settlements_service.application.port.input.GenerateSettlementUseCase;
import com.denys.cupoliquidacion.settlements_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.settlements_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.settlements_service.application.port.output.SettlementRepositoryPort;
import com.denys.cupoliquidacion.settlements_service.domain.enums.GenerationType;
import com.denys.cupoliquidacion.settlements_service.domain.exception.NothingToSettleException;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;
import com.denys.cupoliquidacion.settlements_service.domain.model.SettlementItem;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class SettlementWriter {
    private final SettlementRepositoryPort repo;
    private final AuditPort audit;

    public SettlementWriter(SettlementRepositoryPort repo, AuditPort audit) {
        this.repo = repo; this.audit = audit;
    }

    @Transactional
    public GenerateSettlementUseCase.Result save(UUID accountId, LocalDate start, LocalDate end,
                                                 List<AccountsPort.Line> lines, UUID actorId, GenerationType type, String correlationId) {
        repo.lockAccount(accountId);

        var existing = repo.findActive(accountId, start, end);        // por si ganó otra petición
        if (existing.isPresent()) return new GenerateSettlementUseCase.Result(existing.get(), false);

        Set<UUID> taken = repo.alreadySettled(lines.stream().map(AccountsPort.Line::ledgerEntryId).toList());
        var items = lines.stream()
            .filter(l -> !taken.contains(l.ledgerEntryId()))      // RN-032
            .map(l -> new SettlementItem(UUID.randomUUID(), l.ledgerEntryId(),
                l.type(), l.sourceId(), l.amount()))
            .toList();
        if (items.isEmpty()) throw new NothingToSettleException();

        var s = Settlement.generate(accountId, start, end, type, actorId, items);
        repo.create(s);
        audit.record(new AuditPort.Event("GENERATE_SETTLEMENT", s.id(), null, s.status().name(),
            null, actorId, actorId == null ? "SYSTEM" : "USER", "OK",
            actorId == null ? "SCHEDULER" : "API", correlationId));
        return new GenerateSettlementUseCase.Result(s, true);
    }
}
