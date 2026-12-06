package com.denys.cupoliquidacion.dispatch_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.dispatch_service.application.port.input.CreateDispatchUseCase;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.ProductUnavailableException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/dispatches")
public class DispatchController {
    private final CreateDispatchUseCase create;
    public DispatchController(CreateDispatchUseCase create) { this.create = create; }

    record ItemRequest(@NotNull UUID productId, @NotNull @Positive BigDecimal quantity) {}
    record CreateRequest(@NotNull UUID accountId, @NotNull LocalDate dispatchDate,
                         @NotEmpty List<@Valid ItemRequest> items) {}
    record ItemResponse(UUID productId, String productCode, String productName,
                        BigDecimal quantity, BigDecimal unitPrice, BigDecimal subtotal) {}
    record DispatchResponse(UUID id, String code, UUID accountId, LocalDate dispatchDate,
                            String status, BigDecimal totalAmount, List<ItemResponse> items) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','OPERADOR')")
    DispatchResponse create(@Valid @RequestBody CreateRequest r, @AuthenticationPrincipal Jwt jwt) {
        var d = create.create(r.accountId(), r.dispatchDate(),
            r.items().stream().map(i -> new CreateDispatchUseCase.ItemInput(i.productId(), i.quantity())).toList(),
            UUID.fromString(jwt.getSubject()), MDC.get("correlationId"));
        return new DispatchResponse(d.id(), d.code(), d.accountId(), d.dispatchDate(),
            d.status().name(), d.total(),
            d.items().stream().map(i -> new ItemResponse(i.productId(), i.productCode(),
                i.productName(), i.quantity(), i.unitPrice(), i.subtotal())).toList());
    }

    @ExceptionHandler(ProductUnavailableException.class)
    ResponseEntity<Map<String, String>> unavailable(ProductUnavailableException e) {
        return ResponseEntity.status(422).body(Map.of("code", "PRODUCT_UNAVAILABLE"));
    }
}
