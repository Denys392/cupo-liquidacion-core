package com.denys.cupoliquidacion.payments_service.infrastructure.adapter.output.rest;

import com.denys.cupoliquidacion.payments_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.payments_service.domain.exception.AccountsUnavailableException;
import com.denys.cupoliquidacion.payments_service.domain.exception.CreditRejectedException;
import com.denys.cupoliquidacion.payments_service.domain.exception.ReversalRejectedException;
import com.denys.cupoliquidacion.payments_service.infrastructure.security.ServiceTokenProvider;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class AccountsRestAdapter implements AccountsPort {
    private final RestClient client;
    private final ServiceTokenProvider tokens;
    record ReverseBody(BigDecimal amount, UUID sourceId, UUID originalMovementId) {}

    public AccountsRestAdapter(@Value("${services.accounts-url}") String url,
                               ServiceTokenProvider tokens) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(5000);
        this.client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
        this.tokens = tokens;
    }

    record Body(BigDecimal amount, UUID sourceId) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Result(UUID movementId) {}

    @Override
    public UUID credit(UUID accountId, BigDecimal amount, UUID paymentId, String key) {
        try {
            return client.post().uri("/api/accounts/{id}/payments", accountId)
                .header("Authorization", "Bearer " + tokens.token())
                .header("Idempotency-Key", key)
                .header("X-Correlation-ID", MDC.get("correlationId"))
                .body(new Body(amount, paymentId))
                .retrieve().body(Result.class).movementId();
        } catch (HttpClientErrorException e) {
            int s = e.getStatusCode().value();
            if (s == 409 || s == 404) throw new CreditRejectedException();
            throw new AccountsUnavailableException();
        } catch (RestClientException e) {
            throw new AccountsUnavailableException();
        }
    }

    @Override
    public UUID reverse(UUID accountId, BigDecimal amount, UUID reversalId,
                        UUID originalMovementId, String key) {
        try {
            return client.post().uri("/api/accounts/{id}/reversals", accountId)
                .header("Authorization", "Bearer " + tokens.token())
                .header("Idempotency-Key", key)
                .header("X-Correlation-ID", MDC.get("correlationId"))
                .body(new ReverseBody(amount, reversalId, originalMovementId))
                .retrieve().body(Result.class).movementId();
        } catch (HttpClientErrorException e) {
            int s = e.getStatusCode().value();
            if (s == 409 || s == 404) throw new ReversalRejectedException();
            throw new AccountsUnavailableException();
        } catch (RestClientException e) {
            throw new AccountsUnavailableException();
        }
    }
}
