package com.denys.cupoliquidacion.dispatch_service.application.port.output;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface CatalogPort {
    record ProductInfo(UUID id, String code, String name, BigDecimal unitPrice, boolean active) {}
    Optional<ProductInfo> find(UUID productId);
}
