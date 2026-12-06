package com.denys.cupoliquidacion.accounts_service.application.port.input;

import com.denys.cupoliquidacion.accounts_service.application.usecase.AccountService;
import com.denys.cupoliquidacion.accounts_service.domain.exception.DuplicateAccountException;
import com.denys.cupoliquidacion.accounts_service.domain.model.CustomerAccount;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {
    private final AccountService service;

    public AccountController(AccountService service) { this.service = service; }

    record CreateAccountRequest(@NotBlank @Size(max = 150) String customerName,
                                @NotBlank @Size(max = 20) String documentNumber,
                                @NotNull @PositiveOrZero @Digits(integer = 17, fraction = 2)
                                BigDecimal creditLimit) {}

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

    @ExceptionHandler(DuplicateAccountException.class)
    ResponseEntity<Void> duplicate() {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }
}
