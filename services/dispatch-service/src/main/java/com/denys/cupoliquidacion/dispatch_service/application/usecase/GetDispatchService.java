package com.denys.cupoliquidacion.dispatch_service.application.usecase;

import com.denys.cupoliquidacion.dispatch_service.application.port.input.GetDispatchUseCase;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.DispatchRepositoryPort;
import com.denys.cupoliquidacion.dispatch_service.domain.model.Dispatch;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class GetDispatchService implements GetDispatchUseCase {
    private final DispatchRepositoryPort dispatches;
    public GetDispatchService(DispatchRepositoryPort d) { this.dispatches = d; }

    @Transactional(readOnly = true)
    public Optional<Dispatch> find(UUID id) { return dispatches.findById(id); }
}
