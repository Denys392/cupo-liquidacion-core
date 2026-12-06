package com.denys.cupoliquidacion.identity_service.application.usecase;

import com.denys.cupoliquidacion.identity_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.identity_service.application.port.output.UserRepositoryPort;
import com.denys.cupoliquidacion.identity_service.domain.enums.Role;
import com.denys.cupoliquidacion.identity_service.domain.exception.DuplicateUserException;
import com.denys.cupoliquidacion.identity_service.domain.model.User;
import jakarta.transaction.Transactional;
import org.slf4j.MDC;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.UUID;

@Service
public class CreateUserService {
    private final UserRepositoryPort users;
    private final AuditPort audit;
    private final PasswordEncoder encoder;

    public CreateUserService(UserRepositoryPort users, AuditPort audit, PasswordEncoder encoder) {
        this.users = users;
        this.audit = audit;
        this.encoder = encoder;
    }

    @Transactional
    public UUID create(String username, String email, String password,
                       Role role, UUID actorId) {
        if (users.exists(username, email)) throw new DuplicateUserException();
        UUID id = UUID.randomUUID();
        users.create(new User(id, username, email, encoder.encode(password),
            true, Set.of(role)), actorId);
        audit.recordUserCreated(MDC.get("correlationId"), actorId, id);
        return id;
    }
}
