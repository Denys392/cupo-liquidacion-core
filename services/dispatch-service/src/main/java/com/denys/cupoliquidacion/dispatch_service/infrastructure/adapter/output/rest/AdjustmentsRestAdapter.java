package com.denys.cupoliquidacion.dispatch_service.infrastructure.adapter.output.rest;

import com.denys.cupoliquidacion.dispatch_service.application.port.output.AdjustmentsPort;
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
public class AdjustmentsRestAdapter implements AdjustmentsPort {
    private final RestClient client;
    private final ServiceTokenProvider tokens;

    public AdjustmentsRestAdapter(@Value("${services.adjustments-url}") String url, ServiceTokenProvider tokens) {
        var f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(2000);
        f.setReadTimeout(5000);
        this.client = RestClient.builder().baseUrl(url).requestFactory(f).build();
        this.tokens = tokens;
    }

    record Result(boolean active) {}

    @Override
    public boolean hasActive(UUID dispatchId) {
        try {
            var body = client.get()
                .uri("/api/adjustments/internal/dispatch/{id}/active", dispatchId)
                .header("Authorization", "Bearer " + tokens.token())
                .header("X-Correlation-ID", MDC.get("correlationId"))
                .retrieve()
                .body(Result.class);
            return body != null && body.active();
        } catch (RestClientException e) {
            throw new AccountsUnavailableException();
        }
    }
}
