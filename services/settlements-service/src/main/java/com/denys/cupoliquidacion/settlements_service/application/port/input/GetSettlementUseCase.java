package com.denys.cupoliquidacion.settlements_service.application.port.input;

import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;

import java.util.Optional;
import java.util.UUID;

public interface GetSettlementUseCase { Optional<Settlement> find(UUID id); }
