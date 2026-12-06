package com.denys.cupoliquidacion.accounts_service;

import com.denys.cupoliquidacion.accounts_service.application.usecase.AccountService;
import com.denys.cupoliquidacion.accounts_service.application.usecase.ChargeService;
import com.denys.cupoliquidacion.accounts_service.domain.exception.AccountNotFoundException;
import com.denys.cupoliquidacion.accounts_service.domain.exception.IdempotencyConflictException;
import com.denys.cupoliquidacion.accounts_service.domain.exception.InsufficientCreditException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class ChargeServiceIntegrationTest {

    @Autowired
    AccountService accounts;

    @Autowired
    ChargeService charges;

    @Autowired
    JdbcTemplate jdbcTemplate;

    private UUID crearCuenta(String nombre, String cupo) {
        String doc = UUID.randomUUID().toString().replace("-", "").substring(0, 11);
        return accounts.create(nombre, doc, new BigDecimal(cupo), UUID.randomUUID(), "test").id();
    }

    @Test
    void cargosConcurrentesNuncaSuperanElCupoNiDejanSaldoNegativo() throws Exception {
        UUID accountId = crearCuenta("Don Pepe", "1800.00");
        List<BigDecimal> intentos = List.of(
            new BigDecimal("900.00"),
            new BigDecimal("700.00"),
            new BigDecimal("600.00"),
            new BigDecimal("500.00")
        );

        int hilos = intentos.size();
        ExecutorService pool = Executors.newFixedThreadPool(hilos);
        CountDownLatch listos = new CountDownLatch(hilos);
        CountDownLatch disparar = new CountDownLatch(1);
        List<Future<BigDecimal>> futuros = new ArrayList<>();

        try {
            for (BigDecimal monto : intentos) {
                Callable<BigDecimal> tarea = () -> {
                    listos.countDown();
                    assertTrue(disparar.await(5, TimeUnit.SECONDS));
                    try {
                        charges.charge(
                            accountId,
                            monto,
                            UUID.randomUUID(),
                            UUID.randomUUID().toString(),
                            UUID.randomUUID(),
                            "test"
                        );
                        return monto;
                    } catch (InsufficientCreditException ex) {
                        return BigDecimal.ZERO;
                    }
                };
                futuros.add(pool.submit(tarea));
            }

            assertTrue(listos.await(5, TimeUnit.SECONDS));
            disparar.countDown();

            BigDecimal totalCobrado = BigDecimal.ZERO;
            int aceptados = 0;
            for (Future<BigDecimal> f : futuros) {
                BigDecimal cobrado = f.get(10, TimeUnit.SECONDS);
                if (cobrado.compareTo(BigDecimal.ZERO) > 0) {
                    aceptados++;
                    totalCobrado = totalCobrado.add(cobrado);
                }
            }

            BigDecimal cupoEsperado = new BigDecimal("1800.00").subtract(totalCobrado);
            BigDecimal cupoActual = accounts.find(accountId).orElseThrow().availableCredit();

            assertTrue(aceptados >= 1, "Al menos un cargo válido debió aceptarse");
            assertTrue(totalCobrado.compareTo(new BigDecimal("1800.00")) <= 0,
                "El total cobrado no puede superar el cupo inicial");
            assertEquals(0, cupoEsperado.compareTo(cupoActual),
                "El cupo disponible debe coincidir exactamente con el cupo inicial menos lo cobrado");
            assertTrue(cupoActual.compareTo(BigDecimal.ZERO) >= 0,
                "El cupo disponible nunca puede ser negativo");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void reintentoConMismaClaveRetornaMismoIdYDescuentaUnaSolaVez() {
        UUID accountId = crearCuenta("Bodega Central", "1000.00");
        UUID dispatchId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        UUID id1 = charges.charge(accountId, new BigDecimal("350.00"), dispatchId,
            "idem-001", actorId, "test");
        UUID id2 = charges.charge(accountId, new BigDecimal("350.00"), dispatchId,
            "idem-001", actorId, "test");

        assertNotNull(id1);
        assertEquals(id1, id2);
        assertEquals(0, new BigDecimal("650.00")
            .compareTo(accounts.find(accountId).orElseThrow().availableCredit()));
    }

    @Test
    void mismaClaveConDistintoMontoLanzaConflictoYNoTocaElCupo() {
        UUID accountId = crearCuenta("Minimarket Sol", "1000.00");
        UUID dispatchId = UUID.randomUUID();

        charges.charge(accountId, new BigDecimal("400.00"), dispatchId,
            "idem-conflict", UUID.randomUUID(), "test");

        assertThrows(IdempotencyConflictException.class, () ->
            charges.charge(accountId, new BigDecimal("500.00"), dispatchId,
                "idem-conflict", UUID.randomUUID(), "test")
        );

        assertEquals(0, new BigDecimal("600.00")
            .compareTo(accounts.find(accountId).orElseThrow().availableCredit()));
    }

    @Test
    void cargoExactoAgotaCupoYSiguienteFallaConInsufficientCredit() {
        UUID accountId = crearCuenta("Abarrotes Norte", "500.00");

        charges.charge(accountId, new BigDecimal("500.00"), UUID.randomUUID(),
            "idem-exacto", UUID.randomUUID(), "test");

        assertEquals(0, BigDecimal.ZERO
            .compareTo(accounts.find(accountId).orElseThrow().availableCredit()));

        assertThrows(InsufficientCreditException.class, () ->
            charges.charge(accountId, new BigDecimal("0.01"), UUID.randomUUID(),
                "idem-extra", UUID.randomUUID(), "test")
        );
    }

    @Test
    void cuentaInexistenteLanzaAccountNotFound() {
        assertThrows(AccountNotFoundException.class, () ->
            charges.charge(UUID.randomUUID(), new BigDecimal("100.00"), UUID.randomUUID(),
                "idem-no-account", UUID.randomUUID(), "test")
        );
    }

    @Test
    void registraAuditoriaAlCobrar() {
        UUID accountId = crearCuenta("Comercial Sur", "800.00");
        charges.charge(accountId, new BigDecimal("200.00"), UUID.randomUUID(),
            "idem-audit-" + UUID.randomUUID(), UUID.randomUUID(), "test");

        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM audit_records WHERE entity_id = ?",
            Integer.class,
            accountId
        );

        assertNotNull(count);
        assertTrue(count >= 1);
    }
}
