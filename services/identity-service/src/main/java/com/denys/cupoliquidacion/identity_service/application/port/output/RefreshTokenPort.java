package com.denys.cupoliquidacion.identity_service.application.port.output;

import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenPort {
    void save(UUID userId, String tokenHash);
    Optional<UUID> revoke(String tokenHash);
}
