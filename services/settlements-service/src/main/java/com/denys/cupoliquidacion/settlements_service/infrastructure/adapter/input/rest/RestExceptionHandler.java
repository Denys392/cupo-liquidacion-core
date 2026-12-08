package com.denys.cupoliquidacion.settlements_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.settlements_service.domain.exception.*;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import org.springframework.security.access.AccessDeniedException;

@RestControllerAdvice
public class RestExceptionHandler {
    record Error(String code, String message, String correlationId) {}

    private ResponseEntity<Error> error(HttpStatus s, String code, String msg) {
        return ResponseEntity.status(s).body(new Error(code, msg, MDC.get("correlationId")));
    }

    @ExceptionHandler(SettlementNotFoundException.class)
    ResponseEntity<Error> notFound() { return error(HttpStatus.NOT_FOUND, "SETTLEMENT_NOT_FOUND", "La liquidación no existe."); }

    @ExceptionHandler(InvalidPeriodException.class)
    ResponseEntity<Error> period(InvalidPeriodException e) { return error(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_PERIOD", e.getMessage()); }

    @ExceptionHandler(NothingToSettleException.class)
    ResponseEntity<Error> nothing() { return error(HttpStatus.UNPROCESSABLE_ENTITY, "NOTHING_TO_SETTLE", "No hay movimientos pendientes en ese periodo."); }

    @ExceptionHandler(InvalidStateException.class)
    ResponseEntity<Error> state() { return error(HttpStatus.CONFLICT, "INVALID_STATE", "El estado actual no permite esta operación."); }

    @ExceptionHandler(NotClosableException.class)
    ResponseEntity<Error> notClosable() { return error(HttpStatus.CONFLICT, "NOT_CLOSABLE", "Solo se cierra con saldo cero."); }

    @ExceptionHandler(HasPaymentsException.class)
    ResponseEntity<Error> payments() { return error(HttpStatus.CONFLICT, "HAS_PAYMENTS", "Tiene pagos aplicados: revierta o compense primero."); }

    @ExceptionHandler(AccountsUnavailableException.class)
    ResponseEntity<Error> down() { return error(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE", "El servicio de cuentas no responde."); }

    @ExceptionHandler({MethodArgumentNotValidException.class, ConstraintViolationException.class,
        HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<Error> invalid() { return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Revise los datos enviados."); }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<Error> denied() { return error(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "No tiene permiso para esta operación."); }

    @ExceptionHandler(PaymentExceedsBalanceException.class)
    ResponseEntity<Error> exceeds() { return error(HttpStatus.CONFLICT, "AMOUNT_EXCEEDS_BALANCE", "El importe supera el saldo pendiente de la liquidación."); }

    @ExceptionHandler(IdempotencyConflictException.class)
    ResponseEntity<Error> idem() { return error(HttpStatus.CONFLICT, "IDEMPOTENCY_CONFLICT", "Ese pago ya se aplicó con otros datos."); }

    @ExceptionHandler(AppliedPaymentNotFoundException.class)
    ResponseEntity<Error> paymentNotApplied() { return error(HttpStatus.NOT_FOUND, "PAYMENT_NOT_APPLIED", "Ese pago no está aplicado a la liquidación."); }
}
