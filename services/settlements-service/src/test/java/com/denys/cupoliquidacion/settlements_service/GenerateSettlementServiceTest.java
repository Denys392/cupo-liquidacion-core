package com.denys.cupoliquidacion.settlements_service;

import com.denys.cupoliquidacion.settlements_service.application.port.input.GenerateSettlementUseCase;
import com.denys.cupoliquidacion.settlements_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.settlements_service.application.port.output.SettlementRepositoryPort;
import com.denys.cupoliquidacion.settlements_service.application.usecase.GenerateSettlementService;
import com.denys.cupoliquidacion.settlements_service.application.usecase.SettlementWriter;
import com.denys.cupoliquidacion.settlements_service.domain.enums.GenerationType;
import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.exception.InvalidPeriodException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GenerateSettlementServiceTest {
    @Mock
    SettlementRepositoryPort repo;
    @Mock
    AccountsPort accounts;
    @Mock
    SettlementWriter writer;
    @InjectMocks
    GenerateSettlementService service;

    UUID account = UUID.randomUUID();
    LocalDate lunes = LocalDate.of(2026, 11, 30), domingo = LocalDate.of(2026, 12, 6);

    @Test
    void siYaExisteDevuelveLaMismaSinLlamarACuentas() {                      // RN-034
        var existente = SettlementFixtures.settlement(UUID.randomUUID(), OperationalStatus.ABIERTA, "100");
        when(repo.findActive(account, lunes, domingo)).thenReturn(Optional.of(existente));

        var r = service.generate(account, lunes, UUID.randomUUID(), GenerationType.MANUAL, "c");

        assertFalse(r.created());
        assertSame(existente, r.settlement());
        verifyNoInteractions(accounts, writer);
    }

    @Test
    void pideLosMovimientosDeLunesADomingoEnHoraDeLima() {
        when(repo.findActive(account, lunes, domingo)).thenReturn(Optional.empty());
        when(accounts.movements(eq(account), any(), any())).thenReturn(List.of());
        when(writer.save(any(), any(), any(), any(), any(), any(), any()))
            .thenReturn(new GenerateSettlementUseCase.Result(null, true));

        service.generate(account, lunes, null, GenerationType.AUTOMATICA, "c");

        var desde = ArgumentCaptor.forClass(Instant.class);
        var hasta = ArgumentCaptor.forClass(Instant.class);
        verify(accounts).movements(eq(account), desde.capture(), hasta.capture());
        assertEquals(Instant.parse("2026-11-30T05:00:00Z"), desde.getValue());   // 00:00 Lima
        assertEquals(Instant.parse("2026-12-07T05:00:00Z"), hasta.getValue());   // lunes siguiente 00:00 Lima
    }

    @Test
    void unaSemanaInvalidaNoTocaNada() {
        assertThrows(InvalidPeriodException.class,
            () -> service.generate(account, LocalDate.of(2026, 12, 1), null, GenerationType.MANUAL, "c"));
        verifyNoInteractions(repo, accounts, writer);
    }
}
