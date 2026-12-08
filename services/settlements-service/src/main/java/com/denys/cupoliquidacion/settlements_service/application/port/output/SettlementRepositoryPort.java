package com.denys.cupoliquidacion.settlements_service.application.port.output;

import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;

import java.time.LocalDate;
import java.util.*;

public interface SettlementRepositoryPort {
    void lockAccount(UUID accountId);
    Optional<Settlement> findActive(UUID accountId, LocalDate start, LocalDate end);
    Set<UUID> alreadySettled(Collection<UUID> ledgerEntryIds);
    void create(Settlement s);
    Optional<Settlement> findById(UUID id);
    boolean close(UUID id, UUID by);
    boolean annul(UUID id, String reason);
    List<Settlement> list(UUID accountId, OperationalStatus status, int page, int size);
    long count(UUID accountId, OperationalStatus status);
}
