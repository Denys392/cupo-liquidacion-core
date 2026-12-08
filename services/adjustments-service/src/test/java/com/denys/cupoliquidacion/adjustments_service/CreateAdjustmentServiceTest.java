package com.denys.cupoliquidacion.adjustments_service;

import com.denys.cupoliquidacion.adjustments_service.application.port.input.CreateAdjustmentUseCase;
import com.denys.cupoliquidacion.adjustments_service.application.port.output.DispatchPort;
import com.denys.cupoliquidacion.adjustments_service.application.usecase.AdjustmentWriter;
import com.denys.cupoliquidacion.adjustments_service.application.usecase.CreateAdjustmentService;
import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentStatus;
import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentType;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.DispatchNotConfirmedException;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.QuantityExceededException;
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
class CreateAdjustmentServiceTest {
    @Mock
    DispatchPort dispatches;
    @Mock
    AdjustmentWriter writer;
    @InjectMocks
    CreateAdjustmentService service;

    UUID dispatchId = UUID.randomUUID(), accountId = UUID.randomUUID(), actor = UUID.randomUUID();
    UUID itemId = UUID.randomUUID(), productId = UUID.randomUUID();

    private DispatchPort.Info despacho(String status) {
        return new DispatchPort.Info(dispatchId, accountId, status,
            List.of(new DispatchPort.Line(itemId, productId, new BigDecimal("10"), new BigDecimal("30.00"))));
    }

    private CreateAdjustmentUseCase.ItemInput linea(UUID item, String cantidad) {
        return new CreateAdjustmentUseCase.ItemInput(item, new BigDecimal(cantidad));
    }

    @Test
    void creaLaSolicitudPendienteConElImporteDelDespacho() {
        when(dispatches.find(dispatchId)).thenReturn(Optional.of(despacho("CONFIRMADO")));
        when(writer.save(any(), any(), any())).thenAnswer(i -> i.getArgument(0));

        var a = service.create(dispatchId, AdjustmentType.MERMA, "dañados",
            List.of(linea(itemId, "5")), actor, "c");

        assertEquals(AdjustmentStatus.PENDIENTE, a.status());
        assertEquals(accountId, a.accountId());
        assertEquals(0, new BigDecimal("150.00").compareTo(a.total()));
        verify(writer).save(eq(a), eq(Map.of(itemId, new BigDecimal("10"))), eq("c"));
    }

    @Test
    void soloSobreDespachosConfirmados() {
        when(dispatches.find(dispatchId)).thenReturn(Optional.of(despacho("PENDIENTE")));
        assertThrows(DispatchNotConfirmedException.class, () -> service.create(dispatchId,
            AdjustmentType.MERMA, "x", List.of(linea(itemId, "1")), actor, "c"));
        verifyNoInteractions(writer);
    }

    @Test
    void despachoInexistenteSeTrataComoNoConfirmado() {
        when(dispatches.find(dispatchId)).thenReturn(Optional.empty());
        assertThrows(DispatchNotConfirmedException.class, () -> service.create(dispatchId,
            AdjustmentType.MERMA, "x", List.of(linea(itemId, "1")), actor, "c"));
    }

    @Test
    void rechazaLineasRepetidas() {
        assertThrows(IllegalArgumentException.class, () -> service.create(dispatchId,
            AdjustmentType.MERMA, "x", List.of(linea(itemId, "1"), linea(itemId, "2")), actor, "c"));
        verifyNoInteractions(dispatches, writer);
    }

    @Test
    void rechazaProductosQueNoSonDelDespacho() {
        when(dispatches.find(dispatchId)).thenReturn(Optional.of(despacho("CONFIRMADO")));
        assertThrows(QuantityExceededException.class, () -> service.create(dispatchId,
            AdjustmentType.MERMA, "x", List.of(linea(UUID.randomUUID(), "1")), actor, "c"));
        verifyNoInteractions(writer);
    }
}
