package com.denys.cupoliquidacion.accounts_service.domain.model;

import java.time.Instant;
import java.util.UUID;

public record AuditFilter(Instant from, Instant to, String action, String entityType,
                          UUID entityId, UUID actorId, String result, String correlationId) {}
