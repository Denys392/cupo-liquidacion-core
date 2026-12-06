package com.denys.cupoliquidacion.dispatch_service.application.port.input;

import com.denys.cupoliquidacion.dispatch_service.domain.model.Dispatch;

import java.util.Optional;
import java.util.UUID;

public interface GetDispatchUseCase { Optional<Dispatch> find(UUID id); }
