package com.denys.cupoliquidacion.identity_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.identity_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.identity_service.domain.exception.DuplicateUserException;
import com.denys.cupoliquidacion.identity_service.domain.exception.InvalidCredentialsException;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.OffsetDateTime;
import java.util.UUID;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private final AuditPort audit;

    public GlobalExceptionHandler(AuditPort audit) { this.audit = audit; }

    record ErrorResponse(String timestamp, int status, String code,
                         String message, String correlationId) {}

    @ExceptionHandler(InvalidCredentialsException.class)
    ResponseEntity<ErrorResponse> credentials() {
        return error(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Credenciales no válidas.");
    }

    @ExceptionHandler(DuplicateUserException.class)
    ResponseEntity<ErrorResponse> duplicate() {
        reject("CREATE_USER", "El usuario o correo ya existe");
        return error(HttpStatus.CONFLICT, "DUPLICATE_USER", "El usuario o correo ya existe.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ErrorResponse> denied() {
        reject("CREATE_USER", "Sin permisos");
        return error(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "No tiene permiso para esta operación.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorResponse> invalid() {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Revise los datos enviados.");
    }

    private void reject(String action, String reason) {
        UUID actor = resolveActorId();
        audit.recordRejected(MDC.get("correlationId"), actor, action, reason);
    }

    private UUID resolveActorId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        try {
            return UUID.fromString(auth.getName());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private ResponseEntity<ErrorResponse> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(
            OffsetDateTime.now().toString(), status.value(), code, message,
            MDC.get("correlationId")));
    }
}
