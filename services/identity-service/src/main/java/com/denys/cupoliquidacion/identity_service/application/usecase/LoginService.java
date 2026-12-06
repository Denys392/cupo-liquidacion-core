package com.denys.cupoliquidacion.identity_service.application.usecase;

import com.denys.cupoliquidacion.identity_service.application.port.input.LoginUseCase;
import com.denys.cupoliquidacion.identity_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.identity_service.application.port.output.TokenPort;
import com.denys.cupoliquidacion.identity_service.application.port.output.UserRepositoryPort;
import com.denys.cupoliquidacion.identity_service.domain.exception.InvalidCredentialsException;
import com.denys.cupoliquidacion.identity_service.domain.model.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class LoginService implements LoginUseCase {
    private final UserRepositoryPort users;
    private final PasswordEncoder encoder;
    private final TokenPort tokens;
    private final AuditPort audit;

    public LoginService(UserRepositoryPort users, PasswordEncoder encoder, TokenPort tokens, AuditPort audit) {
        this.users = users;
        this.encoder = encoder;
        this.tokens = tokens;
        this.audit = audit;
    }

    @Override
    public String login(String username, String password, String correlationId) {
        Optional<User> found = users.findByUsername(username);
        boolean valid = found.filter(User::enabled)
            .filter(u -> encoder.matches(password, u.passwordHash()))
            .isPresent();

        audit.recordLogin(correlationId,
            found.map(User::id).orElse(null),
            username,
            found.map(u -> u.roles().toString()).orElse(null),
            valid);

        if (!valid) throw new InvalidCredentialsException();
        return tokens.generate(found.get());
    }
}
