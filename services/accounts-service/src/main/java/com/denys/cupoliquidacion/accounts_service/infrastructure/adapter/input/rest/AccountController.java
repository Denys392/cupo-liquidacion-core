package com.denys.cupoliquidacion.accounts_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.accounts_service.application.port.input.ListAccountsUseCase;
import com.denys.cupoliquidacion.accounts_service.application.port.output.AccountRepositoryPort;
import com.denys.cupoliquidacion.accounts_service.application.usecase.AccountService;
import com.denys.cupoliquidacion.accounts_service.domain.exception.DuplicateAccountException;
import com.denys.cupoliquidacion.accounts_service.domain.model.AccountSummary;
import com.denys.cupoliquidacion.accounts_service.domain.model.CustomerAccount;
import com.denys.cupoliquidacion.accounts_service.domain.model.PageResult;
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
import java.util.UUID;

@RestController
@RequestMapping("/api/accounts")
@Validated
public class AccountController {
    private final AccountService service;
    private final ListAccountsUseCase listAccount;

    public AccountController(AccountService service, ListAccountsUseCase listAccount) { this.service = service;
        this.listAccount = listAccount;
    }

    record CreateAccountRequest(@NotBlank @Size(max = 150) String customerName,
                                @NotBlank @Size(max = 20) String documentNumber,
                                @NotNull @PositiveOrZero @Digits(integer = 17, fraction = 2)
                                BigDecimal creditLimit) {}

    record BalanceResponse(UUID accountId, BigDecimal creditLimit,
                           BigDecimal outstandingDebt, BigDecimal availableCredit) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    CustomerAccount create(@Valid @RequestBody CreateAccountRequest r,
                           @AuthenticationPrincipal Jwt jwt) {
        return service.create(r.customerName(), r.documentNumber(), r.creditLimit(),
            UUID.fromString(jwt.getSubject()), MDC.get("correlationId"));
    }

    @GetMapping("/{id}")
    ResponseEntity<CustomerAccount> find(@PathVariable UUID id) {
        return ResponseEntity.of(service.find(id));
    }

    @GetMapping("/{id}/balance")
    ResponseEntity<BalanceResponse> balance(@PathVariable UUID id) {
        return service.find(id)
            .map(a -> new BalanceResponse(a.id(), a.creditLimit(),
                a.outstandingDebt(), a.availableCredit()))
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/ledger")
    List<AccountRepositoryPort.LedgerEntryView> ledger(@PathVariable UUID id,
                                                       @RequestParam(defaultValue = "0") @Min(0) int page,
                                                       @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.ledger(id, page, size);
    }

    @ExceptionHandler(DuplicateAccountException.class)
    ResponseEntity<Void> duplicate() {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }

    @GetMapping("/active-ids")
    @PreAuthorize("hasRole('SERVICE')")
    List<UUID> activeIds() { return service.activeIds(); }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','OPERADOR')")
    PageResult<AccountSummary> list(
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return listAccount.list(page, size);
    }
}
