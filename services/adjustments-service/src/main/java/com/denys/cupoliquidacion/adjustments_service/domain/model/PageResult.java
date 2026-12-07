package com.denys.cupoliquidacion.adjustments_service.domain.model;

import java.util.List;

public record PageResult<T>(List<T> content, int page, int size, long totalElements) {
    public int totalPages() {
        return (int) Math.ceil((double) totalElements / size);
    }
}
