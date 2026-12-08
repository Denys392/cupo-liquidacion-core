package com.denys.cupoliquidacion.adjustments_service;

import com.denys.cupoliquidacion.adjustments_service.application.port.output.AdjustmentRepositoryPort;
import com.denys.cupoliquidacion.adjustments_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.adjustments_service.application.usecase.AdjustmentWriter;
import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentStatus;
import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentType;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.QuantityExceededException;
import com.denys.cupoliquidacion.adjustments_service.domain.model.Adjustment;
import com.denys.cupoliquidacion.adjustments_service.domain.model.AdjustmentItem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdjustmentWriterTest {
    @Mock
    AdjustmentRepositoryPort repo;
    @Mock
    AuditPort audit;
    @InjectMocks
    AdjustmentWriter writer;

    UUID itemId = UUID.randomUUID();

    private Adjustment ajuste(String cantidad) {
        var item = new AdjustmentItem(UUID.randomUUID(), itemId, UUID.randomUUID(),
            new BigDecimal(cantidad), new BigDecimal("30.00"));
        return new Adjustment(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), AdjustmentType.MERMA,
            "x", AdjustmentStatus.PENDIENTE, UUID.randomUUID(), List.of(item), null);
    }

    @Test
    void permiteHastaLoQueQuedaDelDespacho() {                               // RN-024
        var a = ajuste("4");
        when(repo.reservedQuantity(itemId)).thenReturn(new BigDecimal("6"));
        writer.save(a, Map.of(itemId, new BigDecimal("10")), "c");
        verify(repo).create(a);
        verify(audit).record(eq("c"), any(), eq("CREATE_ADJUSTMENT"), eq(a.id()), eq("SUCCESS"), any());
    }

    @Test
    void rechazaLoQueSuperaLoDisponibleContandoLoReservado() {
        var a = ajuste("5");
        when(repo.reservedQuantity(itemId)).thenReturn(new BigDecimal("6"));
        assertThrows(QuantityExceededException.class,
            () -> writer.save(a, Map.of(itemId, new BigDecimal("10")), "c"));
        verify(repo, never()).create(any());
    }

    @Test
    void bloqueaElDespachoAntesDeCalcular() {
        var a = ajuste("1");
        when(repo.reservedQuantity(itemId)).thenReturn(BigDecimal.ZERO);
        writer.save(a, Map.of(itemId, new BigDecimal("10")), "c");
        InOrder o = inOrder(repo);
        o.verify(repo).lockDispatch(a.dispatchId());
        o.verify(repo).reservedQuantity(itemId);
        o.verify(repo).create(a);
    }
}
