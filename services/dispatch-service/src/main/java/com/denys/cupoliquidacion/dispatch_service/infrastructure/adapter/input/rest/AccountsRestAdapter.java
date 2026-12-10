package com.denys.cupoliquidacion.dispatch_service.infrastructure.adapter.input.rest;
import com.denys.cupoliquidacion.dispatch_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.AccountsUnavailableException;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.CreditRejectedException;
import com.denys.cupoliquidacion.dispatch_service.domain.exception.DispatchConflictException;
import com.denys.cupoliquidacion.dispatch_service.infrastructure.security.ServiceTokenProvider;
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

    record Body(BigDecimal amount, UUID dispatchId) {}
    record Result(UUID movementId) {}
    record CancelBody(BigDecimal amount, UUID sourceId, UUID originalMovementId) {}

    @Override
    public UUID charge(UUID accountId, BigDecimal amount, UUID dispatchId, String key) {
        try {
            return client.post().uri("/api/accounts/{id}/charges", accountId)
                .header("Authorization", "Bearer " + serviceTokenProvider.token())
                .header("Idempotency-Key", key)
                .header("X-Correlation-ID", MDC.get("correlationId"))
                .body(new Body(amount, dispatchId))
                .retrieve().body(Result.class).movementId();
        } catch (HttpClientErrorException.Conflict e) {
            throw new CreditRejectedException();
        } catch (RestClientException e) {
            throw new AccountsUnavailableException();
        }
    }

    @Override
    public UUID cancel(UUID accountId, BigDecimal amount, UUID dispatchId, UUID originalId, String key) {
        try {
            return client.post().uri("/api/accounts/{id}/cancellations", accountId)
                .header("Authorization", "Bearer " + serviceTokenProvider.token())
                .header("Idempotency-Key", key)
                .header("X-Correlation-ID", MDC.get("correlationId"))
                .body(new CancelBody(amount, dispatchId, originalId))
                .retrieve().body(Result.class).movementId();
        } catch (HttpClientErrorException.Conflict e) {
            String b = e.getResponseBodyAsString();
            if (b.contains("EXCEEDS_DEBT"))
                throw new DispatchConflictException("DEBT_ALREADY_PAID",
                    "El cliente ya pagó parte de este despacho. Revierte esos pagos primero.");
            throw new DispatchConflictException("NOT_CANCELLABLE", "Accounts no permite cancelar este cargo.");
        } catch (RestClientException e) {
            throw new AccountsUnavailableException();
        }
    }
}
