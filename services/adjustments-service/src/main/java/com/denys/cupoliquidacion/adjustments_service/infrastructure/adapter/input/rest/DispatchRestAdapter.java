package com.denys.cupoliquidacion.adjustments_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.adjustments_service.application.port.output.DispatchPort;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.DispatchUnavailableException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class DispatchRestAdapter implements DispatchPort {
    private final RestClient client;

    public DispatchRestAdapter(@Value("${services.dispatch-url}") String url) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(5000);
        this.client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Response(UUID id, UUID accountId, String status, List<Item> items) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Item(UUID id, UUID productId, BigDecimal quantity, BigDecimal unitPrice) {}

    @Override
    public Optional<Info> find(UUID dispatchId) {
        var auth = (JwtAuthenticationToken) SecurityContextHolder.getContext().getAuthentication();
        try {
            var r = client.get().uri("/api/dispatches/{id}", dispatchId)
                .header("Authorization", "Bearer " + auth.getToken().getTokenValue())
                .header("X-Correlation-ID", MDC.get("correlationId"))
                .retrieve().body(Response.class);
            if (r == null) return Optional.empty();
            return Optional.of(new Info(r.id(), r.accountId(), r.status(),
                r.items().stream().map(i -> new Line(i.id(), i.productId(),
                    i.quantity(), i.unitPrice())).toList()));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new DispatchUnavailableException();
        }
    }
}
