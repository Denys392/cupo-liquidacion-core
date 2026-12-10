package com.denys.cupoliquidacion.payments_service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import com.denys.cupoliquidacion.payments_service.application.port.input.RegisterPaymentUseCase;
import com.denys.cupoliquidacion.payments_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.SettlementsPort;
import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentMethod;
import com.denys.cupoliquidacion.payments_service.domain.model.Payment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class PaymentRegistrationConcurrencyTest {
    @Autowired
    RegisterPaymentUseCase register;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean SettlementsPort settlements;
    @MockitoBean
    AccountsPort accounts;

    @Test
    void laMismaClaveSimultaneaCreaUnSoloPago() throws Exception {
        UUID settlementId = UUID.randomUUID(), accountId = UUID.randomUUID(), usuario = UUID.randomUUID();
        UUID movimiento = UUID.randomUUID();
        when(settlements.find(settlementId)).thenReturn(Optional.of(
            new SettlementsPort.Info(settlementId, accountId, "ABIERTA", new BigDecimal("1000"))));
        when(accounts.credit(eq(accountId), any(BigDecimal.class), any(UUID.class), anyString()))
            .thenReturn(movimiento);
        String clave = "clave-" + UUID.randomUUID();

        int hilos = 5;
        var pool = Executors.newFixedThreadPool(hilos);
        var listos = new CountDownLatch(hilos);
        var disparar = new CountDownLatch(1);
        List<Future<Payment>> futuros = new ArrayList<>();
        try {
            for (int i = 0; i < hilos; i++) {
                futuros.add(pool.submit(() -> {
                    listos.countDown();
                    assertTrue(disparar.await(5, TimeUnit.SECONDS));
                    return register.register(new RegisterPaymentUseCase.Command(settlementId,
                        new BigDecimal("300.00"), null, PaymentMethod.EFECTIVO, null, usuario, clave, "test"));
                }));
            }
            assertTrue(listos.await(5, TimeUnit.SECONDS));
            disparar.countDown();

            Set<UUID> ids = new HashSet<>();
            for (var f : futuros) ids.add(f.get(15, TimeUnit.SECONDS).id());

            assertEquals(1, ids.size());                  // todos recibieron el mismo pago
            Integer filas = jdbc.queryForObject(
                "SELECT count(*) FROM payments WHERE idempotency_key = ?", Integer.class, clave);
            assertEquals(1, filas);
            assertEquals("APLICADO", jdbc.queryForObject(
                "SELECT status FROM payments WHERE idempotency_key = ?", String.class, clave));
        } finally {
            pool.shutdownNow();
        }
    }
}
