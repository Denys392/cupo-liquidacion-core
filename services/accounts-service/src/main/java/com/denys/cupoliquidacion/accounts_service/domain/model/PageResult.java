package com.denys.cupoliquidacion.accounts_service.domain.model;

import java.util.List;

public record PageResult<T>(List<T> content, int page, int size, long totalElements) {
    public int totalPages() {
        if (size <= 0 || totalElements == 0) {
            return 0;
        }
        return (int) Math.ceil((double) totalElements / size);
    }
}
