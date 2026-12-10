package com.denys.cupoliquidacion.accounts_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.accounts_service.application.usecase.CancellationService;
import com.denys.cupoliquidacion.accounts_service.domain.exception.AccountNotFoundException;
import com.denys.cupoliquidacion.accounts_service.domain.exception.ExcessiveCreditException;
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
public class CancellationController {
    private final CancellationService service;
    public CancellationController(CancellationService s) { this.service = s; }

    record CancelRequest(@NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount,
                         @NotNull UUID sourceId, @NotNull UUID originalMovementId) {}
    record MovementResponse(UUID movementId) {}

    @PostMapping("/cancellations")
    @PreAuthorize("hasRole('SERVICE')")
    MovementResponse cancel(@PathVariable UUID accountId, @RequestHeader("Idempotency-Key") String key,
                            @Valid @RequestBody CancelRequest r) {
        return new MovementResponse(service.cancel(accountId, r.amount(), r.sourceId(),
            r.originalMovementId(), key, MDC.get("correlationId")));
    }

    @ExceptionHandler(AccountNotFoundException.class)
    ResponseEntity<Void> notFound() { return ResponseEntity.notFound().build(); }
    @ExceptionHandler(IdempotencyConflictException.class)
    ResponseEntity<Void> idem() { return ResponseEntity.status(409).build(); }
    @ExceptionHandler(InvalidReversalException.class)
    ResponseEntity<Map<String, String>> notAllowed() {
        return ResponseEntity.status(409).body(Map.of("code", "CANCELLATION_NOT_ALLOWED"));
    }
    @ExceptionHandler(ExcessiveCreditException.class)
    ResponseEntity<Map<String, String>> exceeds() {
        return ResponseEntity.status(409).body(Map.of("code", "EXCEEDS_DEBT"));
    }
}
