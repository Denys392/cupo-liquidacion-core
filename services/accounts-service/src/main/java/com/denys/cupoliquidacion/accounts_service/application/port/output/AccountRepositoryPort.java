package com.denys.cupoliquidacion.accounts_service.application.port.output;

import com.denys.cupoliquidacion.accounts_service.domain.model.CustomerAccount;

import java.util.Optional;
import java.util.UUID;

public interface AccountRepositoryPort {
    boolean existsByDocument(String documentNumber);
    void create(CustomerAccount account);
    Optional<CustomerAccount> findById(UUID id);
}
