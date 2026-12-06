package com.denys.cupoliquidacion.catalog_service.application.usecase;

import com.denys.cupoliquidacion.catalog_service.application.port.input.UpdateProductUseCase;
import com.denys.cupoliquidacion.catalog_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.catalog_service.application.port.output.ProductRepositoryPort;
import com.denys.cupoliquidacion.catalog_service.domain.model.Product;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public class UpdateProductService implements UpdateProductUseCase {
    private final ProductRepositoryPort products;
    private final AuditPort audit;

    public UpdateProductService(ProductRepositoryPort products, AuditPort audit) {
        this.products = products;
        this.audit = audit;
    }

    @Override
    @Transactional
    public Optional<Product> update(UUID id, String name, BigDecimal price, Boolean active,
                                    UUID actorId, String correlationId) {
        return products.findById(id).map(old -> {
            var p = old.withChanges(name, price, active);
            products.update(p);
            audit.record(correlationId, actorId, "UPDATE_PRODUCT", id);
            return p;
        });
    }
}
