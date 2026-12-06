package com.denys.cupoliquidacion.catalog_service.application.port.input;

import com.denys.cupoliquidacion.catalog_service.domain.model.Product;

import java.math.BigDecimal;
import java.util.UUID;

public interface CreateProductUseCase {
    Product create(String code, String name, BigDecimal price, UUID actorId, String correlationId);
}
