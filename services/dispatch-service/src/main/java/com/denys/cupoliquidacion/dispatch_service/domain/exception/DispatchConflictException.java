package com.denys.cupoliquidacion.dispatch_service.domain.exception;

public class DispatchConflictException extends RuntimeException {
    private final String code;
    public DispatchConflictException(String code, String message) { super(message); this.code = code; }
    public String code() { return code; }
}
