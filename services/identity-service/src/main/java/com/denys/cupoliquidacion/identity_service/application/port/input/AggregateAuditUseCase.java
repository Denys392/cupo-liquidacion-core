package com.denys.cupoliquidacion.identity_service.application.port.input;

import com.denys.cupoliquidacion.identity_service.domain.model.AuditFilter;

import java.util.List;
import java.util.Map;

public interface AggregateAuditUseCase {
    record Result(List<Object> data, long total, Map<String, String> sources) {}
    Result aggregate(AuditFilter f, Map<String, String> params, int page, int size, String authorization);
}
