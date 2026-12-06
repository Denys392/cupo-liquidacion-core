package com.denys.cupoliquidacion.catalog_service.application.port.output;

import com.denys.cupoliquidacion.catalog_service.domain.model.Product;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepositoryPort {
    boolean existsByCode(String code);
    void create(Product p);
    Optional<Product> findById(UUID id);
    List<Product> list(Boolean active, int page, int size);
    long count(Boolean active);
    void update(Product p);
}
