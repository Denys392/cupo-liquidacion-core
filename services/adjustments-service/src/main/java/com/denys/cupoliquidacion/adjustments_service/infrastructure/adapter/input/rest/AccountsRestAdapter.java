package com.denys.cupoliquidacion.adjustments_service.infrastructure.adapter.input.rest;

import com.denys.cupoliquidacion.adjustments_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.AccountsUnavailableException;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.CreditRejectedException;
import com.denys.cupoliquidacion.adjustments_service.infrastructure.security.ServiceTokenProvider;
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
    private final ServiceTokenProvider serviceTokenProvider;

    public AccountsRestAdapter(@Value("${services.accounts-url}") String url,
                               ServiceTokenProvider serviceTokenProvider) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(5000);
        this.client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
        this.serviceTokenProvider = serviceTokenProvider;
    }

    record Body(BigDecimal amount, UUID sourceId) {}
    record Result(UUID movementId) {}

    @Override
    public UUID credit(UUID accountId, BigDecimal amount, UUID adjustmentId, String key) {
        try {
            return client.post().uri("/api/accounts/{id}/adjustments", accountId)
                .header("Authorization", "Bearer " + serviceTokenProvider.token())
                .header("Idempotency-Key", key)
                .header("X-Correlation-ID", MDC.get("correlationId"))
                .body(new Body(amount, adjustmentId))
                .retrieve().body(Result.class).movementId();
        } catch (HttpClientErrorException.Conflict e) {
            throw new CreditRejectedException();
        } catch (RestClientException e) {
            throw new AccountsUnavailableException();
        }
    }
}
