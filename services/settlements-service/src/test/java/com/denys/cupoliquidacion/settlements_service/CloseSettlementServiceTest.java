package com.denys.cupoliquidacion.settlements_service;

import java.util.Optional;
import java.util.UUID;

import com.denys.cupoliquidacion.settlements_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.settlements_service.application.port.output.SettlementRepositoryPort;
import com.denys.cupoliquidacion.settlements_service.application.usecase.CloseSettlementService;
import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.exception.InvalidStateException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.NotClosableException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.SettlementNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CloseSettlementServiceTest {
    @Mock
    SettlementRepositoryPort repo;
    @Mock
    AuditPort audit;
    @InjectMocks
    CloseSettlementService service;

    UUID id = UUID.randomUUID(), actor = UUID.randomUUID();

    @Test
    void noCierraConSaldoPendiente() {                                       // RN-039
        when(repo.findById(id)).thenReturn(Optional.of(SettlementFixtures.settlement(id, OperationalStatus.ABIERTA, "500")));
        assertThrows(NotClosableException.class, () -> service.close(id, actor, "c"));
        var ev = ArgumentCaptor.forClass(AuditPort.Event.class);
        verify(audit).recordRejected(ev.capture());                          // RN-058
        assertEquals("RECHAZADO", ev.getValue().result());
        verify(repo, never()).close(any(), any());
    }

    @Test
    void unaLiquidacionCerradaNoSeModifica() {                               // RN-037
        when(repo.findById(id)).thenReturn(Optional.of(SettlementFixtures.settlement(id, OperationalStatus.CERRADA, "0")));
        assertThrows(InvalidStateException.class, () -> service.close(id, actor, "c"));
        verify(repo, never()).close(any(), any());
    }

    @Test
    void cierraConSaldoCeroYRegistraQuien() {                                // RN-041
        var abierta = SettlementFixtures.settlement(id, OperationalStatus.ABIERTA, "0");
        var cerrada = SettlementFixtures.settlement(id, OperationalStatus.CERRADA, "0");
        when(repo.findById(id)).thenReturn(Optional.of(abierta), Optional.of(cerrada));
        when(repo.close(id, actor)).thenReturn(true);

        assertEquals(OperationalStatus.CERRADA, service.close(id, actor, "c").status());
        verify(audit).record(any());
    }

    @Test
    void liquidacionInexistente() {
        when(repo.findById(id)).thenReturn(Optional.empty());
        assertThrows(SettlementNotFoundException.class, () -> service.close(id, actor, "c"));
    }
}
