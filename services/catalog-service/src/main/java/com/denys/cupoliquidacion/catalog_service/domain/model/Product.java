package com.denys.cupoliquidacion.catalog_service.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

public record Product(UUID id, String code, String name, BigDecimal unitPrice, boolean active) {
    public Product {
        if (unitPrice.signum() <= 0) throw new IllegalArgumentException("Precio inválido");
    }
    public Product withChanges(String name, BigDecimal price, Boolean active) {
        return new Product(id, code,
            name != null ? name : this.name,
            price != null ? price : unitPrice,
            active != null ? active : this.active);
    }
}
