package com.denys.cupoliquidacion.dispatch_service.application.usecase;

import com.denys.cupoliquidacion.dispatch_service.application.port.input.ListDispatchesUseCase;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.DispatchRepositoryPort;
import com.denys.cupoliquidacion.dispatch_service.domain.enums.DispatchStatus;
import com.denys.cupoliquidacion.dispatch_service.domain.model.Dispatch;
import com.denys.cupoliquidacion.dispatch_service.domain.model.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ListDispatchesService implements ListDispatchesUseCase {
    private final DispatchRepositoryPort dispatches;
    public ListDispatchesService(DispatchRepositoryPort d) { this.dispatches = d; }

    @Transactional(readOnly = true)
    public PageResult<Dispatch> list(UUID accountId, DispatchStatus status, int page, int size) {
        return new PageResult<>(dispatches.list(accountId, status, page, size),
            page, size, dispatches.count(accountId, status));
    }
}
