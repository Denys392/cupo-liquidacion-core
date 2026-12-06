package com.denys.cupoliquidacion.catalog_service.application.port.input;

import com.denys.cupoliquidacion.catalog_service.domain.model.Product;

import java.util.Optional;
import java.util.UUID;

public interface GetProductUseCase {
    Optional<Product> find(UUID id);
}
