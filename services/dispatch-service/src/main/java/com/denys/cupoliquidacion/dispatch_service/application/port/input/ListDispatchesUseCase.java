package com.denys.cupoliquidacion.dispatch_service.application.port.input;

import com.denys.cupoliquidacion.dispatch_service.domain.enums.DispatchStatus;
import com.denys.cupoliquidacion.dispatch_service.domain.model.Dispatch;
import com.denys.cupoliquidacion.dispatch_service.domain.model.PageResult;

import java.util.UUID;

public interface ListDispatchesUseCase {
    PageResult<Dispatch> list(UUID accountId, DispatchStatus status, int page, int size);
}
