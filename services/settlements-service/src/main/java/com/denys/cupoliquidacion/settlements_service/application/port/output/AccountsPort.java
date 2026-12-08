package com.denys.cupoliquidacion.settlements_service.application.port.output;

import com.denys.cupoliquidacion.settlements_service.domain.enums.SourceType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AccountsPort {
    record Line(UUID ledgerEntryId, SourceType type, BigDecimal amount, UUID sourceId) {}
    List<Line> movements(UUID accountId, Instant from, Instant to);
    List<UUID> activeAccountIds();
}
