package com.denys.cupoliquidacion.settlements_service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.denys.cupoliquidacion.settlements_service.application.port.input.GenerateSettlementUseCase;
import com.denys.cupoliquidacion.settlements_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.settlements_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.settlements_service.application.usecase.AutoSettlementService;
import com.denys.cupoliquidacion.settlements_service.domain.enums.GenerationType;
import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.exception.AccountsUnavailableException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.InvalidPeriodException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.NothingToSettleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AutoSettlementServiceTest {
    @Mock
    AccountsPort accounts;
    @Mock
    GenerateSettlementUseCase generate;
    @Mock
    AuditPort audit;

    AutoSettlementService service;
    LocalDate lunes = LocalDate.of(2026, 11, 30);
    UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID(), d = UUID.randomUUID();

    @BeforeEach
    void init() { service = new AutoSettlementService(accounts, generate, audit, 0); }

    private GenerateSettlementUseCase.Result resultado(boolean creada) {
        return new GenerateSettlementUseCase.Result(
            SettlementFixtures.settlement(UUID.randomUUID(), OperationalStatus.ABIERTA, "10"), creada);
    }

    @Test
    void cuentaGeneradasExistentesOmitidasYFallidas() {
        when(accounts.activeAccountIds()).thenReturn(List.of(a, b, c, d));
        when(generate.generate(eq(a), eq(lunes), any(), any(), any())).thenReturn(resultado(true));
        when(generate.generate(eq(b), eq(lunes), any(), any(), any())).thenReturn(resultado(false));
        when(generate.generate(eq(c), eq(lunes), any(), any(), any())).thenThrow(new NothingToSettleException());
        when(generate.generate(eq(d), eq(lunes), any(), any(), any())).thenThrow(new IllegalStateException("boom"));

        var s = service.run(lunes, null, GenerationType.AUTOMATICA, "c");

        assertEquals(1, s.generated());
        assertEquals(1, s.existing());
        assertEquals(1, s.omitted());
        assertEquals(1, s.failed());
        assertEquals(List.of(d), s.failedAccounts());
        verify(audit, times(3)).record(any());          // omitida + fallida + resumen            RN-036
    }

    @Test
    void reintentaSiCuentasNoRespondeYLuegoAvanza() {
        when(accounts.activeAccountIds()).thenReturn(List.of(a));
        when(generate.generate(eq(a), eq(lunes), any(), any(), any()))
            .thenThrow(new AccountsUnavailableException())
            .thenThrow(new AccountsUnavailableException())
            .thenReturn(resultado(true));

        var s = service.run(lunes, null, GenerationType.AUTOMATICA, "c");

        assertEquals(1, s.generated());
        verify(generate, times(3)).generate(any(), any(), any(), any(), any());
    }

    @Test
    void tras3IntentosLaCuentaQuedaComoFallida() {
        when(accounts.activeAccountIds()).thenReturn(List.of(a));
        when(generate.generate(any(), any(), any(), any(), any())).thenThrow(new AccountsUnavailableException());

        var s = service.run(lunes, null, GenerationType.AUTOMATICA, "c");

        assertEquals(1, s.failed());
        verify(generate, times(3)).generate(any(), any(), any(), any(), any());
    }

    @Test
    void siNoHayCuentasLaCorridaFallaYQuedaAuditada() {
        when(accounts.activeAccountIds()).thenThrow(new AccountsUnavailableException());
        assertThrows(AccountsUnavailableException.class,
            () -> service.run(lunes, null, GenerationType.AUTOMATICA, "c"));
        var ev = ArgumentCaptor.forClass(AuditPort.Event.class);
        verify(audit).record(ev.capture());
        assertEquals("FALLIDO", ev.getValue().result());
    }

    @Test
    void unaSemanaInvalidaAbortaAntesDeConsultar() {
        assertThrows(InvalidPeriodException.class,
            () -> service.run(LocalDate.of(2026, 12, 1), null, GenerationType.AUTOMATICA, "c"));
        verifyNoInteractions(accounts, generate);
    }
}
