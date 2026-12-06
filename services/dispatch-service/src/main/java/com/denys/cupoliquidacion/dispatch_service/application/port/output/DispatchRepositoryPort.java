package com.denys.cupoliquidacion.dispatch_service.application.port.output;

import com.denys.cupoliquidacion.dispatch_service.domain.model.Dispatch;

public interface DispatchRepositoryPort {
    void create(Dispatch d);
}
