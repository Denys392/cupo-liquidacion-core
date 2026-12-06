package com.denys.cupoliquidacion.identity_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.identity_service.application.port.input.LoginUseCase;
import com.denys.cupoliquidacion.identity_service.application.usecase.SessionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final LoginUseCase loginUseCase;
    private final SessionService sessions;

    public AuthController(LoginUseCase loginUseCase, SessionService sessions) {
        this.loginUseCase = loginUseCase;
        this.sessions = sessions;
    }

    record LoginRequest(@NotBlank @Size(max = 80) String username, @NotBlank String password) {}
    record RefreshRequest(@NotBlank String refreshToken) {}
    record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn) {}

    @PostMapping("/login")
    TokenResponse login(@Valid @RequestBody LoginRequest request) {
        String access = loginUseCase.login(request.username(), request.password(),
            MDC.get("correlationId"));
        var s = sessions.issue(request.username());
        return new TokenResponse(access, s.refreshToken(), "Bearer", 900);
    }

    @PostMapping("/refresh")
    TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
        var s = sessions.refresh(request.refreshToken());
        return new TokenResponse(s.accessToken(), s.refreshToken(), "Bearer", 900);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@Valid @RequestBody RefreshRequest request) {
        sessions.logout(request.refreshToken());
    }
}
