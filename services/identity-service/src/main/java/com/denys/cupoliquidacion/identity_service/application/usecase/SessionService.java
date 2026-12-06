package com.denys.cupoliquidacion.identity_service.application.usecase;

import com.denys.cupoliquidacion.identity_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.identity_service.application.port.output.RefreshTokenPort;
import com.denys.cupoliquidacion.identity_service.application.port.output.TokenPort;
import com.denys.cupoliquidacion.identity_service.application.port.output.UserRepositoryPort;
import com.denys.cupoliquidacion.identity_service.domain.exception.InvalidCredentialsException;
import com.denys.cupoliquidacion.identity_service.domain.model.User;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
public class SessionService {
    private final RefreshTokenPort refreshTokens;
    private final UserRepositoryPort users;
    private final TokenPort tokens;
    private final AuditPort audit;
    private final SecureRandom random = new SecureRandom();

    public SessionService(RefreshTokenPort refreshTokens, UserRepositoryPort users,
                          TokenPort tokens, AuditPort audit) {
        this.refreshTokens = refreshTokens;
        this.users = users;
        this.tokens = tokens;
        this.audit = audit;
    }

    public record Session(String accessToken, String refreshToken) {}

    @Transactional
    public Session issue(String username) {
        User user = users.findByUsername(username)
            .filter(User::enabled)
            .orElseThrow(InvalidCredentialsException::new);
        String accessToken = tokens.generate(user);
        String refreshToken = save(user.id());
        return new Session(accessToken, refreshToken);
    }

    @Transactional(noRollbackFor = InvalidCredentialsException.class)
    public Session refresh(String token) {
        String correlationId = MDC.get("correlationId");
        UUID userId = revokeToken(token).orElse(null);
        User user = userId == null ? null
            : users.findById(userId).filter(User::enabled).orElse(null);
        if (user == null) {
            audit.recordSession(correlationId, userId, "REFRESH", "REJECTED");
            throw new InvalidCredentialsException();
        }
        String nextAccessToken = tokens.generate(user);
        String nextRefreshToken = save(userId);
        audit.recordSession(correlationId, userId, "REFRESH", "SUCCESS");
        return new Session(nextAccessToken, nextRefreshToken);
    }

    @Transactional
    public void logout(String token) {
        String correlationId = MDC.get("correlationId");
        Optional<UUID> userId = revokeToken(token);
        audit.recordSession(correlationId, userId.orElse(null), "LOGOUT",
            userId.isPresent() ? "SUCCESS" : "REJECTED");
    }

    private String save(UUID userId) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokens.save(userId, hash(token));
        return token;
    }

    private Optional<UUID> revokeToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return refreshTokens.revoke(hash(token));
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
