package com.denys.cupoliquidacion.identity_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.identity_service.application.port.output.RefreshTokenPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class RefreshTokenPersistenceAdapter implements RefreshTokenPort {
    private final JdbcClient jdbc;

    public RefreshTokenPersistenceAdapter(JdbcClient jdbc) { this.jdbc = jdbc; }

    @Override
    public void save(UUID userId, String tokenHash) {
        jdbc.sql("""
                INSERT INTO refresh_tokens (id, user_id, token_hash, expires_at)
                VALUES (?, ?, ?, now() + interval '7 days')
                """)
            .params(UUID.randomUUID(), userId, tokenHash)
            .update();
    }

    @Override
    public Optional<UUID> revoke(String tokenHash) {
        return jdbc.sql("""
                UPDATE refresh_tokens SET revoked_at = now()
                WHERE token_hash = ? AND revoked_at IS NULL AND expires_at > now()
                RETURNING user_id
                """)
            .param(tokenHash)
            .query(UUID.class)
            .optional();
    }
}
