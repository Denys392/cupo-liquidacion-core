package com.denys.cupoliquidacion.accounts_service;

import com.denys.cupoliquidacion.accounts_service.application.usecase.AccountService;
import com.denys.cupoliquidacion.accounts_service.application.usecase.ChargeService;
import com.denys.cupoliquidacion.accounts_service.domain.exception.InsufficientCreditException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class ChargeConcurrencyTest {

    @Autowired AccountService accounts;
    @Autowired ChargeService charges;

    @Test
    void dosCargosSimultaneosNoPasanElCupo() throws Exception {
        var account = accounts.create("Doña Meche", UUID.randomUUID().toString().substring(0, 15),
            new BigDecimal("1800.00"), UUID.randomUUID(), "test");

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();

        for (BigDecimal amount : List.of(new BigDecimal("1100.00"), new BigDecimal("900.00"))) {
            results.add(pool.submit(() -> {
                start.await();
                try {
                    charges.charge(account.id(), amount, UUID.randomUUID(),
                        UUID.randomUUID().toString(), UUID.randomUUID(), "test");
                    return true;
                } catch (InsufficientCreditException e) {
                    return false;
                }
            }));
        }
        start.countDown();

        long accepted = 0;
        for (var f : results) if (f.get()) accepted++;
        pool.shutdown();

        assertEquals(1, accepted);
        assertTrue(accounts.find(account.id()).orElseThrow()
            .availableCredit().signum() >= 0);
    }

    @Test
    void mismaClaveNoCobraDosVeces() {
        var account = accounts.create("Bodega", UUID.randomUUID().toString().substring(0, 15),
            new BigDecimal("1000.00"), UUID.randomUUID(), "test");
        UUID dispatch = UUID.randomUUID();

        UUID first = charges.charge(account.id(), new BigDecimal("300.00"), dispatch,
            "clave-1", UUID.randomUUID(), "test");
        UUID second = charges.charge(account.id(), new BigDecimal("300.00"), dispatch,
            "clave-1", UUID.randomUUID(), "test");

        assertEquals(first, second);
        assertEquals(0, new BigDecimal("700.00").compareTo(
            accounts.find(account.id()).orElseThrow().availableCredit()));
    }
}
