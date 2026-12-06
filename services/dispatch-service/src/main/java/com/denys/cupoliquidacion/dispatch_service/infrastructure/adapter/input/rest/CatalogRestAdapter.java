package com.denys.cupoliquidacion.dispatch_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.dispatch_service.application.port.output.CatalogPort;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Optional;
import java.util.UUID;

@Component
public class CatalogRestAdapter implements CatalogPort {
    private final RestClient client;

    public CatalogRestAdapter(@Value("${services.catalog-url}") String url) {
        this.client = RestClient.builder().baseUrl(url).build();
    }

    @Override
    public Optional<ProductInfo> find(UUID id) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        String token = ((JwtAuthenticationToken) auth).getToken().getTokenValue();
        try {
            return Optional.ofNullable(client.get().uri("/api/products/{id}", id)
                .header("Authorization", "Bearer " + token)
                .header("X-Correlation-ID", MDC.get("correlationId"))
                .retrieve().body(ProductInfo.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }
}
