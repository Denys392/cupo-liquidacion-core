package com.denys.cupoliquidacion.adjustments_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.adjustments_service.domain.exception.*;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;


@RestControllerAdvice
public class RestExceptionHandler {
    record Error(String code, String message, String correlationId) {}

    private ResponseEntity<Error> error(HttpStatus s, String code, String msg) {
        return ResponseEntity.status(s).body(new Error(code, msg, MDC.get("correlationId")));
    }

    @ExceptionHandler(AdjustmentNotFoundException.class)
    ResponseEntity<Error> notFound() { return error(HttpStatus.NOT_FOUND, "ADJUSTMENT_NOT_FOUND", "La solicitud no existe."); }

    @ExceptionHandler(DispatchNotConfirmedException.class)
    ResponseEntity<Error> notConfirmed() { return error(HttpStatus.UNPROCESSABLE_ENTITY, "DISPATCH_NOT_CONFIRMED", "El despacho no existe o no está confirmado."); }

    @ExceptionHandler(QuantityExceededException.class)
    ResponseEntity<Error> quantity() { return error(HttpStatus.UNPROCESSABLE_ENTITY, "QUANTITY_EXCEEDED", "La cantidad supera la disponible del despacho."); }

    @ExceptionHandler(InvalidDecisionException.class)
    ResponseEntity<Error> decision() { return error(HttpStatus.CONFLICT, "INVALID_DECISION", "La solicitud ya fue decidida o está en proceso."); }

    @ExceptionHandler(CreditRejectedException.class)
    ResponseEntity<Error> credit() { return error(HttpStatus.CONFLICT, "AMOUNT_EXCEEDS_DEBT", "El importe supera la deuda de la cuenta."); }

    @ExceptionHandler(SelfApprovalException.class)
    ResponseEntity<Error> self() { return error(HttpStatus.FORBIDDEN, "SELF_APPROVAL", "No puede aprobar su propia solicitud."); }

    @ExceptionHandler({AccountsUnavailableException.class, DispatchUnavailableException.class})
    ResponseEntity<Error> down() { return error(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE", "Un servicio dependiente no responde."); }

    @ExceptionHandler({MethodArgumentNotValidException.class, ConstraintViolationException.class,
        IllegalArgumentException.class})
    ResponseEntity<Error> invalid() { return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Revise los datos enviados."); }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<Error> denied() { return error(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "No tiene permiso para esta operación."); }
}
