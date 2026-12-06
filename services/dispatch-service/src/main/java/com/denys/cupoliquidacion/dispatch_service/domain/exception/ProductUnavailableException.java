package com.denys.cupoliquidacion.dispatch_service.domain.exception;

import java.util.UUID;

public class ProductUnavailableException extends RuntimeException {
    public ProductUnavailableException(UUID id) { super("Producto no disponible: " + id); }
}
