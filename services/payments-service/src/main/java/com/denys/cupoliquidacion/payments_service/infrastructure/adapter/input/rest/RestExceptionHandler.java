package com.denys.cupoliquidacion.payments_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.payments_service.domain.exception.*;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;


@RestControllerAdvice
public class RestExceptionHandler {
    record Error(String code, String message, String correlationId) {}

    private ResponseEntity<Error> error(HttpStatus s, String code, String msg) {
        return ResponseEntity.status(s).body(new Error(code, msg, MDC.get("correlationId")));
    }

    @ExceptionHandler({PaymentNotFoundException.class, SettlementNotFoundException.class})
    ResponseEntity<Error> notFound() { return error(HttpStatus.NOT_FOUND, "NOT_FOUND", "El pago o la liquidación no existe."); }

    @ExceptionHandler(SettlementNotPayableException.class)
    ResponseEntity<Error> notPayable() { return error(HttpStatus.CONFLICT, "SETTLEMENT_NOT_PAYABLE", "La liquidación no admite pagos."); }

    @ExceptionHandler(PaymentExceedsBalanceException.class)
    ResponseEntity<Error> exceeds() { return error(HttpStatus.CONFLICT, "AMOUNT_EXCEEDS_BALANCE", "El importe supera el saldo pendiente de la liquidación."); }

    @ExceptionHandler(CreditRejectedException.class)
    ResponseEntity<Error> credit() { return error(HttpStatus.CONFLICT, "AMOUNT_EXCEEDS_DEBT", "El importe supera la deuda de la cuenta."); }

    @ExceptionHandler(PaymentRejectedException.class)
    ResponseEntity<Error> rejected() { return error(HttpStatus.CONFLICT, "PAYMENT_REJECTED", "Ese pago fue rechazado antes."); }

    @ExceptionHandler(IdempotencyConflictException.class)
    ResponseEntity<Error> idem() { return error(HttpStatus.CONFLICT, "IDEMPOTENCY_CONFLICT", "Esa clave ya se usó con otros datos."); }

    @ExceptionHandler({SettlementsUnavailableException.class, AccountsUnavailableException.class})
    ResponseEntity<Error> down() { return error(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE", "Un servicio dependiente no responde. El pago se completará solo si quedó registrado."); }

    @ExceptionHandler({MethodArgumentNotValidException.class, ConstraintViolationException.class,
        HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
        MissingRequestHeaderException.class, IllegalArgumentException.class})
    ResponseEntity<Error> invalid() { return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Revise los datos enviados."); }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<Error> denied() { return error(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "No tiene permiso para esta operación."); }

    @ExceptionHandler(PaymentNotReversibleException.class)
    ResponseEntity<Error> notReversible() { return error(HttpStatus.CONFLICT, "PAYMENT_NOT_REVERSIBLE", "Solo se revierten pagos aplicados."); }

    @ExceptionHandler(SettlementLockedException.class)
    ResponseEntity<Error> locked() { return error(HttpStatus.CONFLICT, "SETTLEMENT_LOCKED", "La liquidación está cerrada o anulada: no admite cambios en sus pagos."); }

    @ExceptionHandler(ReversalRejectedException.class)
    ResponseEntity<Error> reversalRejected() { return error(HttpStatus.CONFLICT, "REVERSAL_REJECTED", "La cuenta rechazó la reversión."); }
}
