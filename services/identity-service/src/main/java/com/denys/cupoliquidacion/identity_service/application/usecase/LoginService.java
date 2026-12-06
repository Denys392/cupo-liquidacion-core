package com.denys.cupoliquidacion.identity_service.application.usecase;

import com.denys.cupoliquidacion.identity_service.application.port.input.LoginUseCase;
import com.denys.cupoliquidacion.identity_service.application.port.output.TokenPort;
import com.denys.cupoliquidacion.identity_service.application.port.output.UserRepositoryPort;
import com.denys.cupoliquidacion.identity_service.domain.exception.InvalidCredentialsException;
import com.denys.cupoliquidacion.identity_service.domain.model.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class LoginService implements LoginUseCase {
    private final UserRepositoryPort users;
    private final PasswordEncoder encoder;
    private final TokenPort tokens;

    public LoginService(UserRepositoryPort users, PasswordEncoder encoder, TokenPort tokens) {
        this.users = users;
        this.encoder = encoder;
        this.tokens = tokens;
    }

    @Override
    public String login(String username, String password) {
        User user = users.findByUsername(username)
            .filter(User::enabled)
            .filter(u -> encoder.matches(password, u.passwordHash()))
            .orElseThrow(InvalidCredentialsException::new);
        return tokens.generate(user);
    }
}
