package com.denys.cupoliquidacion.catalog_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.catalog_service.application.port.input.CreateProductUseCase;
import com.denys.cupoliquidacion.catalog_service.application.port.input.GetProductUseCase;
import com.denys.cupoliquidacion.catalog_service.application.port.input.ListProductsUseCase;
import com.denys.cupoliquidacion.catalog_service.application.port.input.UpdateProductUseCase;
import com.denys.cupoliquidacion.catalog_service.application.usecase.*;
import com.denys.cupoliquidacion.catalog_service.domain.exception.DuplicateProductException;
import com.denys.cupoliquidacion.catalog_service.domain.model.Product;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final UpdateProductUseCase updateProductUseCase;
    private final CreateProductUseCase createProductUseCase;
    private final GetProductUseCase getProductUseCase;
    private final ListProductsUseCase listProductsUseCase;

    record Meta(int page, int size, long totalElements, int totalPages, String correlationId) {}
    record PageResponse<T>(boolean success, List<T> data, Meta meta) {}


    public ProductController(UpdateProductUseCase updateProductUseCase, CreateProductUseCase createProductUseCase, GetProductUseCase getProductUseCase, ListProductsUseCase listProductsUseCase) {
        this.updateProductUseCase = updateProductUseCase;
        this.createProductUseCase = createProductUseCase;
        this.getProductUseCase = getProductUseCase;
        this.listProductsUseCase = listProductsUseCase;
    }

    record CreateProductRequest(@NotBlank @Size(max = 60) String code,
                                @NotBlank @Size(max = 150) String name,
                                @NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal unitPrice) {}
    record UpdateProductRequest(@Size(max = 150) String name,
                                @Positive @Digits(integer = 17, fraction = 2) BigDecimal unitPrice,
                                Boolean active) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    Product create(@Valid @RequestBody CreateProductRequest r, @AuthenticationPrincipal Jwt jwt) {
        return createProductUseCase.create(r.code(), r.name(), r.unitPrice(),
            UUID.fromString(jwt.getSubject()), MDC.get("correlationId"));
    }


    @GetMapping
    PageResponse<Product> list(@RequestParam(required = false) Boolean active,
                               @RequestParam(defaultValue = "0") @Min(0) int page,
                               @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var r = listProductsUseCase.list(active, page, size);
        return new PageResponse<>(true, r.content(),
            new Meta(r.page(), r.size(), r.totalElements(), r.totalPages(),
                MDC.get("correlationId")));
    }

    @GetMapping("/{id}")
    ResponseEntity<Product> find(@PathVariable UUID id) {
        return ResponseEntity.of(getProductUseCase.find(id));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    ResponseEntity<Product> update(@PathVariable UUID id, @Valid @RequestBody UpdateProductRequest r,
                                   @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.of(updateProductUseCase.update(id, r.name(), r.unitPrice(), r.active(),
            UUID.fromString(jwt.getSubject()), MDC.get("correlationId")));
    }

    @ExceptionHandler(DuplicateProductException.class)
    ResponseEntity<Void> duplicate() { return ResponseEntity.status(409).build(); }
}
