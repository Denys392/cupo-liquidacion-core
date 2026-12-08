package com.denys.cupoliquidacion.accounts_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.accounts_service.application.usecase.ReversalService;
import com.denys.cupoliquidacion.accounts_service.domain.exception.AccountNotFoundException;
import com.denys.cupoliquidacion.accounts_service.domain.exception.IdempotencyConflictException;
import com.denys.cupoliquidacion.accounts_service.domain.exception.InvalidReversalException;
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
public class ReversalController {
    private final ReversalService service;
    public ReversalController(ReversalService service) { this.service = service; }

    record ReversalRequest(@NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount,
                           @NotNull UUID sourceId, @NotNull UUID originalMovementId) {}
    record MovementResponse(UUID movementId) {}

    @PostMapping("/reversals")
    @PreAuthorize("hasRole('SERVICE')")
    MovementResponse reverse(@PathVariable UUID accountId,
                             @RequestHeader("Idempotency-Key") String key,
                             @Valid @RequestBody ReversalRequest r) {
        return new MovementResponse(service.reverse(accountId, r.amount(), r.sourceId(),
            r.originalMovementId(), key, MDC.get("correlationId")));
    }

    @ExceptionHandler(AccountNotFoundException.class)
    ResponseEntity<Void> notFound() { return ResponseEntity.notFound().build(); }

    @ExceptionHandler(IdempotencyConflictException.class)
    ResponseEntity<Void> conflict() { return ResponseEntity.status(409).build(); }

    @ExceptionHandler(InvalidReversalException.class)
    ResponseEntity<Map<String, String>> notAllowed() {
        return ResponseEntity.status(409).body(Map.of("code", "REVERSAL_NOT_ALLOWED"));
    }
}
