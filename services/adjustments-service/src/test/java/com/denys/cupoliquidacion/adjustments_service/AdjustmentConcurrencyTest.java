package com.denys.cupoliquidacion.adjustments_service;

import com.denys.cupoliquidacion.adjustments_service.application.port.output.AdjustmentRepositoryPort;
import com.denys.cupoliquidacion.adjustments_service.application.usecase.AdjustmentWriter;
import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentStatus;
import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentType;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.QuantityExceededException;
import com.denys.cupoliquidacion.adjustments_service.domain.model.Adjustment;
import com.denys.cupoliquidacion.adjustments_service.domain.model.AdjustmentItem;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class AdjustmentConcurrencyTest {
    @Autowired
    AdjustmentWriter writer;
    @Autowired
    AdjustmentRepositoryPort repo;

    @Test
    void solicitudesSimultaneasNuncaDevuelvenMasDeLoDespachado() throws Exception {
        UUID dispatchId = UUID.randomUUID(), accountId = UUID.randomUUID(), itemId = UUID.randomUUID();
        Map<UUID, BigDecimal> despachado = Map.of(itemId, new BigDecimal("10"));
        int hilos = 5;                                   // cada uno pide 4 de 10: caben 2, no 3

        var pool = Executors.newFixedThreadPool(hilos);
        var listos = new CountDownLatch(hilos);
        var disparar = new CountDownLatch(1);
        List<Future<Boolean>> futuros = new ArrayList<>();
        try {
            for (int i = 0; i < hilos; i++) {
                futuros.add(pool.submit(() -> {
                    var item = new AdjustmentItem(UUID.randomUUID(), itemId, UUID.randomUUID(),
                        new BigDecimal("4"), new BigDecimal("10.00"));
                    var a = new Adjustment(UUID.randomUUID(), dispatchId, accountId, AdjustmentType.MERMA,
                        "prueba", AdjustmentStatus.PENDIENTE, UUID.randomUUID(), List.of(item), null);
                    listos.countDown();
                    assertTrue(disparar.await(5, TimeUnit.SECONDS));
                    try {
                        writer.save(a, despachado, "test");
                        return true;
                    } catch (QuantityExceededException e) {
                        return false;
                    }
                }));
            }
            assertTrue(listos.await(5, TimeUnit.SECONDS));
            disparar.countDown();
            long exitos = 0;
            for (var f : futuros) if (f.get(15, TimeUnit.SECONDS)) exitos++;

            assertEquals(2, exitos);
            assertEquals(0, new BigDecimal("8").compareTo(repo.reservedQuantity(itemId)));
        } finally {
            pool.shutdownNow();
        }
    }
}
