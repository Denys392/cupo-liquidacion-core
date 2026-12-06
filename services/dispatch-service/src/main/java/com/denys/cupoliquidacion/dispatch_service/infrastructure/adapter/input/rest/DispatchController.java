package com.denys.cupoliquidacion.dispatch_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.dispatch_service.application.port.input.ConfirmDispatchUseCase;
import com.denys.cupoliquidacion.dispatch_service.application.port.input.CreateDispatchUseCase;
import com.denys.cupoliquidacion.dispatch_service.application.port.input.GetDispatchUseCase;
import com.denys.cupoliquidacion.dispatch_service.application.port.input.ListDispatchesUseCase;
import com.denys.cupoliquidacion.dispatch_service.domain.enums.DispatchStatus;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.AccountsUnavailableException;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.CreditRejectedException;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.DispatchNotFoundException;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.ProductUnavailableException;
import com.denys.cupoliquidacion.dispatch_service.domain.model.Dispatch;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/dispatches")
public class DispatchController {
    private final CreateDispatchUseCase create;
    private final GetDispatchUseCase get;
    private final ListDispatchesUseCase list;
    private final ConfirmDispatchUseCase confirm;

    public DispatchController(CreateDispatchUseCase create,
                              GetDispatchUseCase get,
                              ListDispatchesUseCase list,
                              ConfirmDispatchUseCase confirm) {
        this.create = create;
        this.get = get;
        this.list = list;
        this.confirm = confirm;
    }

    record ItemRequest(@NotNull UUID productId, @NotNull @Positive BigDecimal quantity) {}
    record CreateRequest(@NotNull UUID accountId, @NotNull LocalDate dispatchDate,
                         @NotEmpty List<@Valid ItemRequest> items) {}
    record ItemResponse(UUID id, UUID productId, String productCode, String productName,
                        BigDecimal quantity, BigDecimal unitPrice, BigDecimal subtotal) {}
    record DispatchResponse(UUID id, String code, UUID accountId, LocalDate dispatchDate,
                            String status, BigDecimal totalAmount, List<ItemResponse> items) {}
    record Meta(int page, int size, long totalElements, int totalPages, String correlationId) {}
    record PageResponse<T>(boolean success, List<T> data, Meta meta) {}

    private DispatchResponse toResponse(Dispatch d) {
        return new DispatchResponse(
            d.id(),
            d.code(),
            d.accountId(),
            d.dispatchDate(),
            d.status().name(),
            d.total(),
            d.items().stream()
                .map(i -> new ItemResponse(
                    i.id(),
                    i.productId(),
                    i.productCode(),
                    i.productName(),
                    i.quantity(),
                    i.unitPrice(),
                    i.subtotal()
                ))
                .toList()
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','OPERADOR')")
    DispatchResponse create(@Valid @RequestBody CreateRequest r, @AuthenticationPrincipal Jwt jwt) {
        var d = create.create(
            r.accountId(),
            r.dispatchDate(),
            r.items().stream()
                .map(i -> new CreateDispatchUseCase.ItemInput(i.productId(), i.quantity()))
                .toList(),
            UUID.fromString(jwt.getSubject()),
            MDC.get("correlationId")
        );
        return toResponse(d);
    }

    @GetMapping("/{id}")
    ResponseEntity<DispatchResponse> find(@PathVariable UUID id) {
        return ResponseEntity.of(get.find(id).map(this::toResponse));
    }

    @GetMapping
    PageResponse<DispatchResponse> list(@RequestParam(required = false) UUID accountId,
                                        @RequestParam(required = false) DispatchStatus status,
                                        @RequestParam(defaultValue = "0") @Min(0) int page,
                                        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var r = list.list(accountId, status, page, size);
        return new PageResponse<>(
            true,
            r.content().stream().map(this::toResponse).toList(),
            new Meta(r.page(), r.size(), r.totalElements(), r.totalPages(), MDC.get("correlationId"))
        );
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    DispatchResponse confirm(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return toResponse(confirm.confirm(id, UUID.fromString(jwt.getSubject()),
            MDC.get("correlationId")));
    }

    @ExceptionHandler(DispatchNotFoundException.class)
    ResponseEntity<Void> notFound() { return ResponseEntity.notFound().build(); }

    @ExceptionHandler(CreditRejectedException.class)
    ResponseEntity<Map<String, String>> noCredit() {
        return ResponseEntity.status(409).body(Map.of("code", "INSUFFICIENT_CREDIT_LIMIT"));
    }

    @ExceptionHandler(AccountsUnavailableException.class)
    ResponseEntity<Map<String, String>> down() {
        return ResponseEntity.status(503).body(Map.of("code", "ACCOUNTS_UNAVAILABLE"));
    }
}
