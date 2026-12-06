package com.denys.cupoliquidacion.catalog_service.application.usecase;

import com.denys.cupoliquidacion.catalog_service.application.port.input.CreateProductUseCase;
import com.denys.cupoliquidacion.catalog_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.catalog_service.application.port.output.ProductRepositoryPort;
import com.denys.cupoliquidacion.catalog_service.domain.exception.DuplicateProductException;
import com.denys.cupoliquidacion.catalog_service.domain.model.Product;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

public class CreateProductService implements CreateProductUseCase {
    private final ProductRepositoryPort products;
    private final AuditPort audit;

    public CreateProductService(ProductRepositoryPort products, AuditPort audit) {
        this.products = products;
        this.audit = audit;
    }

    @Override
    @Transactional
    public Product create(String code, String name, BigDecimal price,
                          UUID actorId, String correlationId) {
        if (products.existsByCode(code)) throw new DuplicateProductException();
        var p = new Product(UUID.randomUUID(), code, name, price, true);
        products.create(p);
        audit.record(correlationId, actorId, "CREATE_PRODUCT", p.id());
        return p;
    }
}
