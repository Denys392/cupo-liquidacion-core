package com.denys.cupoliquidacion.accounts_service.application.port.input;

import com.denys.cupoliquidacion.accounts_service.domain.model.AccountSummary;
import com.denys.cupoliquidacion.accounts_service.domain.model.PageResult;

public interface ListAccountsUseCase {
    PageResult<AccountSummary> list(int page, int size);
}
