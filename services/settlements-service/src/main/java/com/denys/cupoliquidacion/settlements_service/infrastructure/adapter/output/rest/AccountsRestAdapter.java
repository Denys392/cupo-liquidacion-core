package com.denys.cupoliquidacion.settlements_service.infrastructure.adapter.output.rest;

import com.denys.cupoliquidacion.settlements_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.settlements_service.domain.enums.SourceType;
import com.denys.cupoliquidacion.settlements_service.domain.exception.AccountsUnavailableException;
import com.denys.cupoliquidacion.settlements_service.infrastructure.security.ServiceTokenProvider;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class AccountsRestAdapter implements AccountsPort {
    private static final String CARGO = "DISPATCH_CHARGE";
    private static final String AJUSTE = "ADJUSTMENT_CREDIT";
    private static final String CANCEL = "DISPATCH_CANCELLATION";

    private final RestClient client;
    private final ServiceTokenProvider tokens;

    public AccountsRestAdapter(@Value("${services.accounts-url}") String url,
                               ServiceTokenProvider tokens) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(5000);
        this.client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
        this.tokens = tokens;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Entry(UUID id, String movementType, BigDecimal amount, UUID sourceEntityId) {}

    @Override
    public List<Line> movements(UUID accountId, Instant from, Instant to) {
        try {
            var entries = client.get()
                .uri("/api/accounts/{id}/ledger/period?from={from}&to={to}", accountId, from, to)
                .header("Authorization", "Bearer " + tokens.token())
                .header("X-Correlation-ID", MDC.get("correlationId"))
                .retrieve().body(new ParameterizedTypeReference<List<Entry>>() {});
            if (entries == null) return List.of();
            return entries.stream()
                .filter(e -> CARGO.equals(e.movementType()) || AJUSTE.equals(e.movementType())
                    || CANCEL.equals(e.movementType()))
                .map(e -> new Line(e.id(),
                    CARGO.equals(e.movementType()) ? SourceType.CARGO : SourceType.AJUSTE,
                    e.amount(), e.sourceEntityId()))
                .toList();
        } catch (RestClientException e) {
            throw new AccountsUnavailableException();
        }
    }

    @Override
    public List<UUID> activeAccountIds() {
        try {
            var ids = client.get().uri("/api/accounts/active-ids")
                .header("Authorization", "Bearer " + tokens.token())
                .header("X-Correlation-ID", MDC.get("correlationId"))
                .retrieve().body(new ParameterizedTypeReference<List<UUID>>() {});
            return ids == null ? List.of() : ids;
        } catch (RestClientException e) {
            throw new AccountsUnavailableException();
        }
    }
}
