package com.denys.cupoliquidacion.identity_service.application.port.output;

import com.denys.cupoliquidacion.identity_service.domain.model.User;

import java.util.Optional;

public interface UserRepositoryPort {
    Optional<User> findByUsername(String username);
}
