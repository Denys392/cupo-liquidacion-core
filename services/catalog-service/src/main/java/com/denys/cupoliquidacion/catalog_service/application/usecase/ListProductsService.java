package com.denys.cupoliquidacion.catalog_service.application.usecase;

import com.denys.cupoliquidacion.catalog_service.application.port.input.ListProductsUseCase;
import com.denys.cupoliquidacion.catalog_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.catalog_service.application.port.output.ProductRepositoryPort;
import com.denys.cupoliquidacion.catalog_service.domain.model.PageResult;
import com.denys.cupoliquidacion.catalog_service.domain.model.Product;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public class ListProductsService implements ListProductsUseCase {
    private final ProductRepositoryPort products;
    private final AuditPort audit;

    public ListProductsService(ProductRepositoryPort products, AuditPort audit) {
        this.products = products;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Product> list(Boolean active, int page, int size) {
        return new PageResult<>(products.list(active, page, size),
            page, size, products.count(active));
    }
}
