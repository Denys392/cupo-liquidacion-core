package com.denys.cupoliquidacion.settlements_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.settlements_service.application.port.input.*;
import com.denys.cupoliquidacion.settlements_service.application.usecase.LedgerEntryQueryService;
import com.denys.cupoliquidacion.settlements_service.domain.enums.GenerationType;
import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/settlements")
public class SettlementController {
    private final GenerateSettlementUseCase generate;
    private final CloseSettlementUseCase close;
    private final AnnulSettlementUseCase annul;
    private final GetSettlementUseCase get;
    private final ListSettlementsUseCase list;
    private final ApplyPaymentUseCase applyPayment;
    private final ReversePaymentUseCase reversePayment;
    private final GenerateBatchUseCase batch;
    private final SubmitReviewUseCase submitReview;
    private final ReopenSettlementUseCase reopen;
    private final LedgerEntryQueryService entries;

    public SettlementController(GenerateSettlementUseCase generate, CloseSettlementUseCase close,
                                AnnulSettlementUseCase annul, GetSettlementUseCase get,
                                ListSettlementsUseCase list, ApplyPaymentUseCase applyPayment, ReversePaymentUseCase reversePayment, GenerateBatchUseCase batch, SubmitReviewUseCase submitReview, ReopenSettlementUseCase reopen, LedgerEntryQueryService entries) {
        this.generate = generate; this.close = close; this.annul = annul;
        this.get = get; this.list = list;
        this.applyPayment = applyPayment;
        this.reversePayment = reversePayment;
        this.batch = batch;
        this.submitReview = submitReview;
        this.reopen = reopen;
        this.entries = entries;
    }

    record GenerateRequest(@NotNull UUID accountId, @NotNull LocalDate periodStart) {}
    record AnnulRequest(@NotBlank @Size(max = 500) String reason) {}
    record ItemResponse(UUID ledgerEntryId, String sourceType, UUID sourceId, BigDecimal amount) {}
    record SettlementResponse(UUID id, UUID accountId, LocalDate periodStart, LocalDate periodEnd,
                              String generationType, String operationalStatus, String paymentStatus,
                              BigDecimal grossAmount, BigDecimal adjustmentsAmount, BigDecimal netAmount,
                              BigDecimal paidAmount, BigDecimal outstandingAmount, List<ItemResponse> items) {}
    record ApplyPaymentRequest(@NotNull UUID paymentId,
                               @NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount) {}
    record BatchRequest(@NotNull LocalDate periodStart) {}
    record ReopenRequest(@NotBlank String reason) {}
    record SettledResponse(boolean settled) {}

    private SettlementResponse toResponse(Settlement s) {
        return new SettlementResponse(s.id(), s.accountId(), s.periodStart(), s.periodEnd(),
            s.generationType().name(), s.status().name(), s.paymentStatus().name(),
            s.grossAmount(), s.adjustmentsAmount(), s.netAmount(), s.paidAmount(),
            s.outstandingAmount(),
            s.items().stream().map(i -> new ItemResponse(i.ledgerEntryId(),
                i.sourceType().name(), i.sourceId(), i.amount())).toList());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    ResponseEntity<SettlementResponse> generate(@Valid @RequestBody GenerateRequest r,
                                                @AuthenticationPrincipal Jwt jwt) {
        var res = generate.generate(r.accountId(), r.periodStart(),
            UUID.fromString(jwt.getSubject()), GenerationType.MANUAL, MDC.get("correlationId"));
        return ResponseEntity.status(res.created() ? HttpStatus.CREATED : HttpStatus.OK)
            .body(toResponse(res.settlement()));
    }

    @GetMapping("/{id}")
    ResponseEntity<SettlementResponse> find(@PathVariable UUID id) {
        return ResponseEntity.of(get.find(id).map(this::toResponse));
    }

    @GetMapping
    Map<String, Object> list(@RequestParam(required = false) UUID accountId,
                             @RequestParam(required = false) OperationalStatus status,
                             @RequestParam(defaultValue = "0") @Min(0) int page,
                             @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var r = list.list(accountId, status, page, size);
        return Map.of("success", true,
            "data", r.content().stream().map(this::toResponse).toList(),
            "meta", Map.of("page", r.page(), "size", r.size(),
                "totalElements", r.totalElements(), "totalPages", r.totalPages(),
                "correlationId", MDC.get("correlationId")));
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    SettlementResponse close(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return toResponse(close.close(id, UUID.fromString(jwt.getSubject()), MDC.get("correlationId")));
    }

    @PostMapping("/{id}/annul")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    SettlementResponse annul(@PathVariable UUID id, @Valid @RequestBody AnnulRequest r,
                             @AuthenticationPrincipal Jwt jwt) {
        return toResponse(annul.annul(id, r.reason(), UUID.fromString(jwt.getSubject()),
            MDC.get("correlationId")));
    }


    @PostMapping("/{id}/payments")
    @PreAuthorize("hasRole('SERVICE')")
    SettlementResponse applyPayment(@PathVariable UUID id, @Valid @RequestBody ApplyPaymentRequest r) {
        return toResponse(applyPayment.apply(id, r.paymentId(), r.amount(), MDC.get("correlationId")));
    }

    @PostMapping("/{id}/payments/{paymentId}/reversal")
    @PreAuthorize("hasRole('SERVICE')")
    SettlementResponse reversePayment(@PathVariable UUID id, @PathVariable UUID paymentId) {
        return toResponse(reversePayment.reverse(id, paymentId, MDC.get("correlationId")));
    }

    @PostMapping("/batch")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    GenerateBatchUseCase.Summary batch(@Valid @RequestBody BatchRequest r, @AuthenticationPrincipal Jwt jwt) {
        return batch.run(r.periodStart(), UUID.fromString(jwt.getSubject()),
            GenerationType.MANUAL, MDC.get("correlationId"));
    }

    @PostMapping("/{id}/submit-review")
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','OPERADOR')")
    SettlementResponse submitReview(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return toResponse(submitReview.submit(id, UUID.fromString(jwt.getSubject()), MDC.get("correlationId")));
    }

    @PostMapping("/{id}/reopen")
    @PreAuthorize("hasRole('ADMIN')")
    SettlementResponse reopen(@PathVariable UUID id, @Valid @RequestBody ReopenRequest r,
                              @AuthenticationPrincipal Jwt jwt) {
        return toResponse(reopen.reopen(id, r.reason(), UUID.fromString(jwt.getSubject()), MDC.get("correlationId")));
    }

    @GetMapping("/internal/entries/{entryId}/settled")
    @PreAuthorize("hasRole('SERVICE')")
    SettledResponse settled(@PathVariable UUID entryId) {
        return new SettledResponse(entries.isSettled(entryId));
    }
}
