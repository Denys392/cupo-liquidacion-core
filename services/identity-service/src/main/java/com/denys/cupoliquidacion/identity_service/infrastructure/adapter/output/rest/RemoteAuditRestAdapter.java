package com.denys.cupoliquidacion.identity_service.infrastructure.adapter.output.rest;

import com.denys.cupoliquidacion.identity_service.application.port.output.RemoteAuditPort;
import com.denys.cupoliquidacion.identity_service.infrastructure.config.AuditProperties;
import org.slf4j.MDC;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class RemoteAuditRestAdapter implements RemoteAuditPort {
    private final Map<String, RestClient> clients = new LinkedHashMap<>();

    public RemoteAuditRestAdapter(AuditProperties props) {
        var f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(2000); f.setReadTimeout(5000);
        props.sources().forEach((name, url) ->
            clients.put(name, RestClient.builder().baseUrl(url).requestFactory(f).build()));
    }

    record Meta(long totalElements) {}
    record Body(List<Map<String, Object>> data, Meta meta) {}

    @Override public Set<String> sources() { return clients.keySet(); }

    @Override
    public Remote fetch(String source, Map<String, String> params, String authorization) {
        Body b = clients.get(source).get().uri(u -> {
                u.path("/api/audit-records");
                params.forEach(u::queryParam);
                return u.build();
            })
            .header("Authorization", authorization)
            .header("X-Correlation-ID", String.valueOf(MDC.get("correlationId")))
            .retrieve().body(Body.class);
        return new Remote(b.data(), b.meta().totalElements());
    }
}
