package com.denys.cupoliquidacion.settlements_service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.denys.cupoliquidacion.settlements_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.settlements_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.settlements_service.application.port.output.SettlementRepositoryPort;
import com.denys.cupoliquidacion.settlements_service.application.usecase.SettlementWriter;
import com.denys.cupoliquidacion.settlements_service.domain.enums.GenerationType;
import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.enums.SourceType;
import com.denys.cupoliquidacion.settlements_service.domain.exception.NothingToSettleException;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SettlementWriterTest {
    @Mock
    SettlementRepositoryPort repo;
    @Mock
    AuditPort audit;
    @InjectMocks
    SettlementWriter writer;

    UUID account = UUID.randomUUID();
    LocalDate lunes = LocalDate.of(2026, 11, 30), domingo = LocalDate.of(2026, 12, 6);

    private AccountsPort.Line linea(SourceType t, String monto) {
        return new AccountsPort.Line(UUID.randomUUID(), t, new BigDecimal(monto), UUID.randomUUID());
    }

    @Test
    void excluyeLosMovimientosQueYaEstanEnOtraLiquidacion() {                // RN-032
        var a = linea(SourceType.CARGO, "1100");
        var b = linea(SourceType.CARGO, "600");
        var c = linea(SourceType.AJUSTE, "150");
        when(repo.findActive(account, lunes, domingo)).thenReturn(Optional.empty());
        when(repo.alreadySettled(any())).thenReturn(Set.of(b.ledgerEntryId()));

        var r = writer.save(account, lunes, domingo, List.of(a, b, c), null, GenerationType.AUTOMATICA, "c");

        assertTrue(r.created());
        var guardada = ArgumentCaptor.forClass(Settlement.class);
        verify(repo).create(guardada.capture());
        assertEquals(2, guardada.getValue().items().size());
        assertEquals(0, new BigDecimal("950").compareTo(guardada.getValue().netAmount()));
    }

    @Test
    void siTodoYaEstabaLiquidadoNoCreaNada() {
        var a = linea(SourceType.CARGO, "100");
        when(repo.findActive(account, lunes, domingo)).thenReturn(Optional.empty());
        when(repo.alreadySettled(any())).thenReturn(Set.of(a.ledgerEntryId()));
        assertThrows(NothingToSettleException.class,
            () -> writer.save(account, lunes, domingo, List.of(a), null, GenerationType.AUTOMATICA, "c"));
        verify(repo, never()).create(any());
    }

    @Test
    void siOtraPeticionGanoDevuelveLaExistente() {
        var existente = SettlementFixtures.settlement(UUID.randomUUID(), OperationalStatus.ABIERTA, "100");
        when(repo.findActive(account, lunes, domingo)).thenReturn(Optional.of(existente));
        var r = writer.save(account, lunes, domingo, List.of(linea(SourceType.CARGO, "5")), null,
            GenerationType.MANUAL, "c");
        assertFalse(r.created());
        verify(repo, never()).create(any());
    }

    @Test
    void lasAutomaticasIdentificanAlProceso() {                              // RN-055
        when(repo.findActive(account, lunes, domingo)).thenReturn(Optional.empty());
        when(repo.alreadySettled(any())).thenReturn(Set.of());
        writer.save(account, lunes, domingo, List.of(linea(SourceType.CARGO, "5")), null,
            GenerationType.AUTOMATICA, "c");
        var ev = ArgumentCaptor.forClass(AuditPort.Event.class);
        verify(audit).record(ev.capture());
        assertEquals("SYSTEM", ev.getValue().actorType());
        assertEquals("SCHEDULER", ev.getValue().source());
    }
}
