package com.denys.cupoliquidacion.identity_service.application.port.output;

import com.denys.cupoliquidacion.identity_service.domain.model.User;

import java.util.Optional;
import java.util.UUID;

public interface UserRepositoryPort {
    Optional<User> findByUsername(String username);
    boolean exists(String username, String email);
    void create(User user, UUID assignedBy);
    Optional<User> findById(UUID id);
}
