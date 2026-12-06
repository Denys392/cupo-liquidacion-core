package com.denys.cupoliquidacion.identity_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.identity_service.application.usecase.CreateUserService;
import com.denys.cupoliquidacion.identity_service.domain.enums.Role;
import com.denys.cupoliquidacion.identity_service.domain.exception.DuplicateUserException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final CreateUserService service;

    public UserController(CreateUserService service) { this.service = service; }

    record CreateUserRequest(@NotBlank @Size(max = 80) String username,
                             @NotBlank @Email @Size(max = 150) String email,
                             @NotBlank @Size(min = 8, max = 72) String password,
                             @NotNull Role role) {}
    record CreatedResponse(UUID id) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    CreatedResponse create(@Valid @RequestBody CreateUserRequest r,
                           @AuthenticationPrincipal Jwt jwt) {
        return new CreatedResponse(service.create(r.username(), r.email(), r.password(),
            r.role(), UUID.fromString(jwt.getSubject())));
    }

//    @ExceptionHandler(DuplicateUserException.class)
    ResponseEntity<Void> duplicate() {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }
}
