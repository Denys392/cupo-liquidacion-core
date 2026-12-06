package com.denys.cupoliquidacion.catalog_service.application.port.input;

import com.denys.cupoliquidacion.catalog_service.domain.model.Product;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface UpdateProductUseCase {
    Optional<Product> update(UUID id, String name, BigDecimal price, Boolean active,
                             UUID actorId, String correlationId);
}
