package com.denys.cupoliquidacion.accounts_service.application.usecase;

import com.denys.cupoliquidacion.accounts_service.application.port.input.ListAccountsUseCase;
import com.denys.cupoliquidacion.accounts_service.application.port.output.AccountRepositoryPort;
import com.denys.cupoliquidacion.accounts_service.domain.model.AccountSummary;
import com.denys.cupoliquidacion.accounts_service.domain.model.PageResult;
import org.springframework.stereotype.Service;

@Service
public class ListAccountsService implements ListAccountsUseCase {
    private static final int MAX_SIZE = 100;
    private final AccountRepositoryPort accountRepositoryPort;

    public ListAccountsService(AccountRepositoryPort accountRepositoryPort) {
        this.accountRepositoryPort = accountRepositoryPort;
    }

    @Override
    public PageResult<AccountSummary> list(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = size <= 0 ? 20 : Math.min(size, MAX_SIZE);
        return accountRepositoryPort.findAllPaged(safePage, safeSize);
    }
}
