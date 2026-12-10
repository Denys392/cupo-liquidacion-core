package com.denys.cupoliquidacion.settlements_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.settlements_service.application.port.input.QueryAuditUseCase;
import com.denys.cupoliquidacion.settlements_service.domain.model.AuditFilter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.slf4j.MDC;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/audit-records")
public class AuditController {
    private final QueryAuditUseCase query;
    public AuditController(QueryAuditUseCase query) { this.query = query; }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    Map<String, Object> list(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
        @RequestParam(required = false) String action,
        @RequestParam(required = false) String entityType,
        @RequestParam(required = false) UUID entityId,
        @RequestParam(required = false) UUID actorId,
        @RequestParam(required = false) String result,
        @RequestParam(required = false) String correlationId,
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(500) int size) {
        var r = query.query(new AuditFilter(from, to, action, entityType, entityId, actorId,
            result, correlationId), page, size);
        return Map.of("success", true, "data", r.content(),
            "meta", Map.of("page", page, "size", size, "totalElements", r.total(),
                "totalPages", (int) Math.ceil(r.total() / (double) size),
                "correlationId", String.valueOf(MDC.get("correlationId"))));
    }
}
