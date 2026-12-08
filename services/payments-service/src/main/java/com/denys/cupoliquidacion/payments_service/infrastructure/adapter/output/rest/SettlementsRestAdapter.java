package com.denys.cupoliquidacion.payments_service.infrastructure.adapter.output.rest;

import com.denys.cupoliquidacion.payments_service.application.port.output.SettlementsPort;
import com.denys.cupoliquidacion.payments_service.domain.exception.SettlementRejectedException;
import com.denys.cupoliquidacion.payments_service.domain.exception.SettlementsUnavailableException;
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
import java.util.Optional;
import java.util.UUID;

@Component
public class SettlementsRestAdapter implements SettlementsPort {
    private final RestClient client;
    private final ServiceTokenProvider tokens;

    public SettlementsRestAdapter(@Value("${services.settlements-url}") String url,
                                  ServiceTokenProvider tokens) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(5000);
        this.client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
        this.tokens = tokens;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Response(UUID id, UUID accountId, String operationalStatus, BigDecimal outstandingAmount) {}
    record ApplyBody(UUID paymentId, BigDecimal amount) {}

    @Override
    public Optional<Info> find(UUID settlementId) {
        try {
            var r = client.get().uri("/api/settlements/{id}", settlementId)
                .header("Authorization", "Bearer " + tokens.token())
                .header("X-Correlation-ID", MDC.get("correlationId"))
                .retrieve().body(Response.class);
            return r == null ? Optional.empty()
                : Optional.of(new Info(r.id(), r.accountId(), r.operationalStatus(), r.outstandingAmount()));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new SettlementsUnavailableException();
        }
    }

    @Override
    public void apply(UUID settlementId, UUID paymentId, BigDecimal amount) {
        try {
            client.post().uri("/api/settlements/{id}/payments", settlementId)
                .header("Authorization", "Bearer " + tokens.token())
                .header("X-Correlation-ID", MDC.get("correlationId"))
                .body(new ApplyBody(paymentId, amount))
                .retrieve().toBodilessEntity();
        } catch (HttpClientErrorException e) {
            int s = e.getStatusCode().value();
            if (s == 404 || s == 409 || s == 422) throw new SettlementRejectedException();
            throw new SettlementsUnavailableException();
        } catch (RestClientException e) {
            throw new SettlementsUnavailableException();
        }
    }

    @Override
    public void reverse(UUID settlementId, UUID paymentId) {
        try {
            client.post().uri("/api/settlements/{id}/payments/{pid}/reversal", settlementId, paymentId)
                .header("Authorization", "Bearer " + tokens.token())
                .header("X-Correlation-ID", MDC.get("correlationId"))
                .retrieve().toBodilessEntity();
        } catch (HttpClientErrorException e) {
            int s = e.getStatusCode().value();
            if (s == 404 || s == 409 || s == 422) throw new SettlementRejectedException();
            throw new SettlementsUnavailableException();
        } catch (RestClientException e) {
            throw new SettlementsUnavailableException();
        }
    }

}
