package com.denys.cupoliquidacion.payments_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.payments_service.application.port.input.GetPaymentUseCase;
import com.denys.cupoliquidacion.payments_service.application.port.input.ListPaymentsUseCase;
import com.denys.cupoliquidacion.payments_service.application.port.input.RegisterPaymentUseCase;
import com.denys.cupoliquidacion.payments_service.application.port.input.ReversePaymentUseCase;
import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentMethod;
import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentStatus;
import com.denys.cupoliquidacion.payments_service.domain.model.Payment;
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
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final RegisterPaymentUseCase register;
    private final GetPaymentUseCase get;
    private final ListPaymentsUseCase list;
    private final ReversePaymentUseCase reverse;

    public PaymentController(RegisterPaymentUseCase register, GetPaymentUseCase get,
                             ListPaymentsUseCase list, ReversePaymentUseCase reverse) {
        this.register = register; this.get = get; this.list = list;
        this.reverse = reverse;
    }

    record RegisterRequest(@NotNull UUID settlementId,
                           @NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount,
                           LocalDate paymentDate,
                           @NotNull PaymentMethod paymentMethod,
                           @Size(max = 100) String reference) {}
    record PaymentResponse(UUID id, UUID settlementId, UUID accountId, BigDecimal amount,
                           LocalDate paymentDate, String paymentMethod, String reference,
                           String status, UUID ledgerEntryId) {}
    record ReversalRequest(@NotBlank @Size(max = 500) String reason) {}
    record ReversalResponse(UUID id, UUID paymentId, String reason, String status, UUID ledgerEntryId) {}

    private PaymentResponse toResponse(Payment p) {
        return new PaymentResponse(p.id(), p.settlementId(), p.accountId(), p.amount(),
            p.paymentDate(), p.method().name(), p.reference(), p.status().name(),
            p.ledgerEntryId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','OPERADOR')")
    PaymentResponse register(@RequestHeader("Idempotency-Key") @NotBlank @Size(max = 100) String key,
                             @Valid @RequestBody RegisterRequest r, @AuthenticationPrincipal Jwt jwt) {
        return toResponse(register.register(new RegisterPaymentUseCase.Command(
            r.settlementId(), r.amount(), r.paymentDate(), r.paymentMethod(), r.reference(),
            UUID.fromString(jwt.getSubject()), key, MDC.get("correlationId"))));
    }

    @GetMapping("/{id}")
    ResponseEntity<PaymentResponse> find(@PathVariable UUID id) {
        return ResponseEntity.of(get.find(id).map(this::toResponse));
    }

    @GetMapping
    Map<String, Object> list(@RequestParam(required = false) UUID settlementId,
                             @RequestParam(required = false) PaymentStatus status,
                             @RequestParam(defaultValue = "0") @Min(0) int page,
                             @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var r = list.list(settlementId, status, page, size);
        return Map.of("success", true,
            "data", r.content().stream().map(this::toResponse).toList(),
            "meta", Map.of("page", r.page(), "size", r.size(),
                "totalElements", r.totalElements(), "totalPages", r.totalPages(),
                "correlationId", MDC.get("correlationId")));
    }

    @PostMapping("/{id}/reversals")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    ReversalResponse reverse(@PathVariable UUID id, @Valid @RequestBody ReversalRequest r,
                             @AuthenticationPrincipal Jwt jwt) {
        var x = reverse.reverse(id, r.reason(), UUID.fromString(jwt.getSubject()),
            MDC.get("correlationId"));
        return new ReversalResponse(x.id(), x.paymentId(), x.reason(), x.status().name(), x.ledgerEntryId());
    }
}
