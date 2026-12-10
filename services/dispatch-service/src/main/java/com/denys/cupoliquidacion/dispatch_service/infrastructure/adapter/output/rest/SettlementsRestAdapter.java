package com.denys.cupoliquidacion.dispatch_service.infrastructure.adapter.output.rest;

import com.denys.cupoliquidacion.dispatch_service.application.port.output.SettlementsPort;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.AccountsUnavailableException;
import com.denys.cupoliquidacion.dispatch_service.infrastructure.security.ServiceTokenProvider;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.UUID;

@Component
public class SettlementsRestAdapter implements SettlementsPort {
    private final RestClient client;
    private final ServiceTokenProvider tokens;

    public SettlementsRestAdapter(@Value("${services.settlements-url}") String url, ServiceTokenProvider tokens) {
        var f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(2000); f.setReadTimeout(5000);
        this.client = RestClient.builder().baseUrl(url).requestFactory(f).build();
        this.tokens = tokens;
    }
    record Result(boolean settled) {}

    @Override
    public boolean isSettled(UUID entryId) {
        try {
            return client.get().uri("/api/settlements/internal/entries/{id}/settled", entryId)
                .header("Authorization", "Bearer " + tokens.token())
                .header("X-Correlation-ID", MDC.get("correlationId"))
                .retrieve().body(Result.class).settled();
        } catch (RestClientException e) { throw new AccountsUnavailableException(); }
    }
}
