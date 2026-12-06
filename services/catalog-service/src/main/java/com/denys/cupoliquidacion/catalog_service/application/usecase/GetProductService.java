package com.denys.cupoliquidacion.catalog_service.application.usecase;

import com.denys.cupoliquidacion.catalog_service.application.port.input.GetProductUseCase;
import com.denys.cupoliquidacion.catalog_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.catalog_service.application.port.output.ProductRepositoryPort;
import com.denys.cupoliquidacion.catalog_service.domain.model.Product;

import java.util.Optional;
import java.util.UUID;

public class GetProductService implements GetProductUseCase {
    private final ProductRepositoryPort products;
    private final AuditPort audit;

    public GetProductService(ProductRepositoryPort products, AuditPort audit) {
        this.products = products;
        this.audit = audit;
    }

    @Override
    public Optional<Product> find(UUID id) { return products.findById(id); }
}
