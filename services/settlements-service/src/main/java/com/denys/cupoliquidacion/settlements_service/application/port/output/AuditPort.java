package com.denys.cupoliquidacion.settlements_service.application.port.output;

import java.util.UUID;

public interface AuditPort {
    record Event(String action, UUID entityId, String before, String after, String reason,
                 UUID actorId, String actorType, String result, String source,
                 String correlationId) {}
    void record(Event e);
    void recordRejected(Event e);
}
