package com.denys.cupoliquidacion.adjustments_service.domain.model;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AuditRecord(UUID auditId, String correlationId, UUID actorId, String actorType,
                          String username, String roleSnapshot, String serviceName, String action, String entityType,
                          UUID entityId, String beforeState, String afterState, String reason, String result,
                          OffsetDateTime occurredAt, String source) {}
