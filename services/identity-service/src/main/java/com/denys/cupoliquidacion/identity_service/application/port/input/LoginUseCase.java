package com.denys.cupoliquidacion.identity_service.application.port.input;

public interface LoginUseCase {
//    String login(String username, String password);
    String login(String username, String password, String correlationId);
}
