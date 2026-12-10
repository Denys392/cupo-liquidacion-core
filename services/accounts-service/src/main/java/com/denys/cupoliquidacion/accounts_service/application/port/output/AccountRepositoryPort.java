package com.denys.cupoliquidacion.accounts_service.application.port.output;

import com.denys.cupoliquidacion.accounts_service.domain.model.AccountSummary;
import com.denys.cupoliquidacion.accounts_service.domain.model.CustomerAccount;
import com.denys.cupoliquidacion.accounts_service.domain.model.PageResult;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountRepositoryPort {
    boolean existsByDocument(String documentNumber);
    void create(CustomerAccount account);
    Optional<CustomerAccount> findById(UUID id);
    List<LedgerEntryView> ledger(UUID accountId, int page, int size);
    record LedgerEntryView(UUID id, String movementType, String direction, BigDecimal amount,
                           String sourceService, String sourceEntityType, UUID sourceEntityId,
                           OffsetDateTime occurredAt) {}
    List<UUID> activeIds();
    PageResult<AccountSummary> findAllPaged(int page, int size);
}
