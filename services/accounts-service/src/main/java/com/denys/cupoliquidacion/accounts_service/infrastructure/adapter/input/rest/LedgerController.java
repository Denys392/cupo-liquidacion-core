package com.denys.cupoliquidacion.accounts_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.accounts_service.application.port.input.ListLedgerUseCase;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/accounts")
public class LedgerController {
    private final ListLedgerUseCase list;
    public LedgerController(ListLedgerUseCase list) { this.list = list; }

    record EntryResponse(UUID id, String movementType, String direction, BigDecimal amount,
                         String sourceService, UUID sourceEntityId, Instant occurredAt) {}

    @GetMapping("/{id}/ledger/period")
    @PreAuthorize("hasRole('SERVICE')")
    List<EntryResponse> ledger(@PathVariable UUID id,
                               @RequestParam Instant from, @RequestParam Instant to) {
        return list.list(id, from, to).stream()
            .map(m -> new EntryResponse(m.id(), m.movementType(), m.direction(), m.amount(),
                m.sourceService(), m.sourceEntityId(), m.occurredAt()))
            .toList();
    }
}
