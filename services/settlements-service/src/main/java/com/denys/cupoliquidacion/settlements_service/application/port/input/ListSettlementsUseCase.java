package com.denys.cupoliquidacion.settlements_service.application.port.input;

import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.model.PageResult;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;

import java.util.UUID;

public interface ListSettlementsUseCase {
    PageResult<Settlement> list(UUID accountId, OperationalStatus status, int page, int size);
}
