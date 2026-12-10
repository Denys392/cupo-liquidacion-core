package com.denys.cupoliquidacion.identity_service.application.port.output;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface RemoteAuditPort {
    record Remote(List<Map<String, Object>> data, long total) {}
    Set<String> sources();
    Remote fetch(String source, Map<String, String> params, String authorization);
}
