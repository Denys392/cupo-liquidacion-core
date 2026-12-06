package com.denys.cupoliquidacion.accounts_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.accounts_service.application.usecase.CreditService;
import com.denys.cupoliquidacion.accounts_service.domain.exception.ExcessiveCreditException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/accounts/{accountId}")
public class CreditController {
    private final CreditService service;

    public CreditController(CreditService service) { this.service = service; }

    record CreditRequest(@NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount,
                         @NotNull UUID sourceId) {}
    record MovementResponse(UUID movementId) {}

    @PostMapping("/payments")
    @PreAuthorize("hasRole('SERVICE')")
    MovementResponse payment(@PathVariable UUID accountId,
                             @RequestHeader("Idempotency-Key") String key,
                             @Valid @RequestBody CreditRequest r) {
        return new MovementResponse(service.credit(accountId, r.amount(), r.sourceId(), key,
            "PAYMENT", "payments-service", "Payment", "REGISTER_PAYMENT",
            null, MDC.get("correlationId")));
    }

    @PostMapping("/adjustments")
    @PreAuthorize("hasRole('SERVICE')")
    MovementResponse adjustment(@PathVariable UUID accountId,
                                @RequestHeader("Idempotency-Key") String key,
                                @Valid @RequestBody CreditRequest r) {
        return new MovementResponse(service.credit(accountId, r.amount(), r.sourceId(), key,
            "ADJUSTMENT_CREDIT", "adjustments-service", "Adjustment", "REGISTER_ADJUSTMENT",
            null, MDC.get("correlationId")));
    }

    @ExceptionHandler(ExcessiveCreditException.class)
    ResponseEntity<Map<String, String>> excessive() {
        return ResponseEntity.status(409).body(Map.of("code", "AMOUNT_EXCEEDS_DEBT"));
    }
}
