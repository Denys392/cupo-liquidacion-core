package com.denys.cupoliquidacion.accounts_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.accounts_service.application.usecase.ChargeService;
import com.denys.cupoliquidacion.accounts_service.domain.exception.AccountNotFoundException;
import com.denys.cupoliquidacion.accounts_service.domain.exception.IdempotencyConflictException;
import com.denys.cupoliquidacion.accounts_service.domain.exception.InsufficientCreditException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/accounts/{accountId}/charges")
public class ChargeController {
    private final ChargeService service;

    public ChargeController(ChargeService service) { this.service = service; }

    record ChargeRequest(@NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount,
                         @NotNull UUID dispatchId) {}
    record ChargeResponse(UUID movementId) {}

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','OPERADOR')")
    ChargeResponse charge(@PathVariable UUID accountId,
                          @RequestHeader("Idempotency-Key") String key,
                          @Valid @RequestBody ChargeRequest r,
                          @AuthenticationPrincipal Jwt jwt) {
        return new ChargeResponse(service.charge(accountId, r.amount(), r.dispatchId(), key,
            UUID.fromString(jwt.getSubject()), MDC.get("correlationId")));
    }

    @ExceptionHandler(AccountNotFoundException.class)
    ResponseEntity<Void> notFound() { return ResponseEntity.notFound().build(); }

    @ExceptionHandler(IdempotencyConflictException.class)
    ResponseEntity<Void> conflict() { return ResponseEntity.status(409).build(); }

    @ExceptionHandler(InsufficientCreditException.class)
    ResponseEntity<Map<String, String>> noCredit() {
        return ResponseEntity.status(409).body(Map.of("code", "INSUFFICIENT_CREDIT_LIMIT"));
    }
}
