package com.denys.cupoliquidacion.catalog_service.infrastructure.config;

import com.denys.cupoliquidacion.catalog_service.application.port.input.CreateProductUseCase;
import com.denys.cupoliquidacion.catalog_service.application.port.input.GetProductUseCase;
import com.denys.cupoliquidacion.catalog_service.application.port.input.ListProductsUseCase;
import com.denys.cupoliquidacion.catalog_service.application.port.input.UpdateProductUseCase;
import com.denys.cupoliquidacion.catalog_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.catalog_service.application.port.output.ProductRepositoryPort;
import com.denys.cupoliquidacion.catalog_service.application.usecase.CreateProductService;
import com.denys.cupoliquidacion.catalog_service.application.usecase.GetProductService;
import com.denys.cupoliquidacion.catalog_service.application.usecase.ListProductsService;
import com.denys.cupoliquidacion.catalog_service.application.usecase.UpdateProductService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCaseConfig {

    @Bean
    CreateProductUseCase createProductUseCase(ProductRepositoryPort products, AuditPort audit) {
        return new CreateProductService(products, audit);
    }

    @Bean
    GetProductUseCase getProductUseCase(ProductRepositoryPort products, AuditPort audit) {
        return new GetProductService(products, audit);
    }

    @Bean
    ListProductsUseCase listProductsUseCase(ProductRepositoryPort products, AuditPort audit) {
        return new ListProductsService(products, audit);
    }

    @Bean
    UpdateProductUseCase updateProductUseCase(ProductRepositoryPort products, AuditPort audit) {
        return new UpdateProductService(products, audit);
    }
}
