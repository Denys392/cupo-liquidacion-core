package com.denys.cupoliquidacion.identity_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.identity_service.application.port.input.LoginUseCase;
import com.denys.cupoliquidacion.identity_service.domain.exception.InvalidCredentialsException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final LoginUseCase loginUseCase;

    public AuthController(LoginUseCase loginUseCase) { this.loginUseCase = loginUseCase; }

    record LoginRequest(@NotBlank @Size(max = 80) String username, @NotBlank String password) {}
    record TokenResponse(String accessToken, String tokenType, long expiresIn) {}

    @PostMapping("/login")
    TokenResponse login(@Valid @RequestBody LoginRequest request,
                        @RequestHeader(value = "X-Correlation-ID", required = false) String header) {
        String correlationId = (header == null || header.isBlank() || header.length() > 100)
            ? UUID.randomUUID().toString() : header;
        String token = loginUseCase.login(request.username(), request.password(), correlationId);
        return new TokenResponse(token, "Bearer", 900);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    ResponseEntity<Void> invalidCredentials() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
}
