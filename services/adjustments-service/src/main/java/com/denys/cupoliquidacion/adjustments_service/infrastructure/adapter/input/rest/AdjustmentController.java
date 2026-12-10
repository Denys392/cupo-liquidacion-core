package com.denys.cupoliquidacion.adjustments_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.adjustments_service.application.port.input.*;
import com.denys.cupoliquidacion.adjustments_service.application.usecase.DispatchAdjustmentsQueryService;
import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentStatus;
import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentType;
import com.denys.cupoliquidacion.adjustments_service.domain.model.Adjustment;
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
import java.util.Map;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/adjustments")
public class AdjustmentController {
    private final CreateAdjustmentUseCase create;
    private final ApproveAdjustmentUseCase approve;
    private final RejectAdjustmentUseCase reject;
    private final GetAdjustmentUseCase get;
    private final ListAdjustmentsUseCase list;
    private final DispatchAdjustmentsQueryService dispatchQuery;

    public AdjustmentController(CreateAdjustmentUseCase create, ApproveAdjustmentUseCase approve,
                                RejectAdjustmentUseCase reject, GetAdjustmentUseCase get,
                                ListAdjustmentsUseCase list, DispatchAdjustmentsQueryService dispatchQuery) {
        this.create = create; this.approve = approve; this.reject = reject;
        this.get = get; this.list = list;
        this.dispatchQuery = dispatchQuery;
    }

    record ItemRequest(@NotNull UUID dispatchItemId,
                       @NotNull @Positive @Digits(integer = 15, fraction = 4) BigDecimal quantity) {}
    record CreateRequest(@NotNull UUID dispatchId, @NotNull AdjustmentType adjustmentType,
                         @NotBlank @Size(max = 500) String reason,
                         @NotEmpty List<@Valid ItemRequest> items) {}
    record DecisionRequest(@NotBlank @Size(max = 500) String reason) {}
    record ItemResponse(UUID dispatchItemId, UUID productId, BigDecimal quantity,
                        BigDecimal unitAmount, BigDecimal totalAmount) {}
    record AdjustmentResponse(UUID id, UUID dispatchId, UUID accountId, String adjustmentType,
                              String reason, String status, BigDecimal totalAmount,
                              List<ItemResponse> items) {}
    record ActiveResponse(boolean active) {}

    private AdjustmentResponse toResponse(Adjustment a) {
        return new AdjustmentResponse(a.id(), a.dispatchId(), a.accountId(), a.type().name(),
            a.reason(), a.status().name(), a.total(),
            a.items().stream().map(i -> new ItemResponse(i.dispatchItemId(), i.productId(),
                i.quantity(), i.unitAmount(), i.total())).toList());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','OPERADOR')")
    AdjustmentResponse create(@Valid @RequestBody CreateRequest r, @AuthenticationPrincipal Jwt jwt) {
        var a = create.create(r.dispatchId(), r.adjustmentType(), r.reason(),
            r.items().stream().map(i -> new CreateAdjustmentUseCase.ItemInput(
                i.dispatchItemId(), i.quantity())).toList(),
            UUID.fromString(jwt.getSubject()), MDC.get("correlationId"));
        return toResponse(a);
    }

    @GetMapping("/{id}")
    ResponseEntity<AdjustmentResponse> find(@PathVariable UUID id) {
        return ResponseEntity.of(get.find(id).map(this::toResponse));
    }

    @GetMapping
    Map<String, Object> list(@RequestParam(required = false) UUID dispatchId,
                             @RequestParam(required = false) AdjustmentStatus status,
                             @RequestParam(defaultValue = "0") @Min(0) int page,
                             @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var r = list.list(dispatchId, status, page, size);
        return Map.of("success", true,
            "data", r.content().stream().map(this::toResponse).toList(),
            "meta", Map.of("page", r.page(), "size", r.size(),
                "totalElements", r.totalElements(), "totalPages", r.totalPages(),
                "correlationId", MDC.get("correlationId")));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    AdjustmentResponse approve(@PathVariable UUID id, @Valid @RequestBody DecisionRequest r,
                               @AuthenticationPrincipal Jwt jwt) {
        return toResponse(approve.approve(id, r.reason(),
            UUID.fromString(jwt.getSubject()), MDC.get("correlationId")));
    }

    @PostMapping("/{id}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    void reject(@PathVariable UUID id, @Valid @RequestBody DecisionRequest r,
                @AuthenticationPrincipal Jwt jwt) {
        reject.reject(id, r.reason(), UUID.fromString(jwt.getSubject()), MDC.get("correlationId"));
    }

    @GetMapping("/internal/dispatch/{dispatchId}/active")
    @PreAuthorize("hasRole('SERVICE')")
    ActiveResponse active(@PathVariable UUID dispatchId) {
        return new ActiveResponse(dispatchQuery.hasActive(dispatchId));
    }
}
