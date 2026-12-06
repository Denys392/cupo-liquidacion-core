package com.denys.cupoliquidacion.catalog_service.application.port.input;

import com.denys.cupoliquidacion.catalog_service.domain.model.PageResult;
import com.denys.cupoliquidacion.catalog_service.domain.model.Product;

import java.util.List;

public interface ListProductsUseCase {
    PageResult<Product> list(Boolean active, int page, int size);
}
