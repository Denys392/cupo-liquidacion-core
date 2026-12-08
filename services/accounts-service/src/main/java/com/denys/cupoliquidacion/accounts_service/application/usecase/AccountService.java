package com.denys.cupoliquidacion.accounts_service.application.usecase;

import com.denys.cupoliquidacion.accounts_service.application.port.output.AccountRepositoryPort;
import com.denys.cupoliquidacion.accounts_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.accounts_service.domain.exception.DuplicateAccountException;
import com.denys.cupoliquidacion.accounts_service.domain.model.CustomerAccount;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class AccountService {
    private final AccountRepositoryPort accounts;
    private final AuditPort audit;

    public AccountService(AccountRepositoryPort accounts, AuditPort audit) {
        this.accounts = accounts;
        this.audit = audit;
    }

    @Transactional
    public CustomerAccount create(String name, String document, BigDecimal limit,
                                  UUID actorId, String correlationId) {
        if (accounts.existsByDocument(document)) throw new DuplicateAccountException();
        var account = new CustomerAccount(UUID.randomUUID(), name, document,
            limit, BigDecimal.ZERO, "ACTIVE");
        accounts.create(account);
        audit.accountCreated(correlationId, actorId, account.id());
        return account;
    }

    public Optional<CustomerAccount> find(UUID id) {
        return accounts.findById(id);
    }

    public List<AccountRepositoryPort.LedgerEntryView> ledger(UUID id, int page, int size) {
        return accounts.ledger(id, page, size);
    }

    public List<UUID> activeIds() { return accounts.activeIds(); }
}
