package com.denys.cupoliquidacion.catalog_service.infrastructure.adapter.input.rest;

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
    private final UpdateProductService updateProductService;
    private final CreateProductService createProductService;
    private final GetProductService getProductService;
    private final ListProductsService listProductsService;

    public ProductController(UpdateProductService updateProductService, CreateProductService createProductService, GetProductService getProductService, ListProductsService listProductsService) {
        this.updateProductService = updateProductService;
        this.createProductService = createProductService;
        this.getProductService = getProductService;
        this.listProductsService = listProductsService;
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
        return createProductService.create(r.code(), r.name(), r.unitPrice(),
            UUID.fromString(jwt.getSubject()), MDC.get("correlationId"));
    }

    @GetMapping
    List<Product> list(@RequestParam(required = false) Boolean active,
                       @RequestParam(defaultValue = "0") @Min(0) int page,
                       @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return listProductsService.list(active, page, size);
    }

    @GetMapping("/{id}")
    ResponseEntity<Product> find(@PathVariable UUID id) {
        return ResponseEntity.of(getProductService.find(id));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    ResponseEntity<Product> update(@PathVariable UUID id, @Valid @RequestBody UpdateProductRequest r,
                                   @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.of(updateProductService.update(id, r.name(), r.unitPrice(), r.active(),
            UUID.fromString(jwt.getSubject()), MDC.get("correlationId")));
    }

    @ExceptionHandler(DuplicateProductException.class)
    ResponseEntity<Void> duplicate() { return ResponseEntity.status(409).build(); }
}
