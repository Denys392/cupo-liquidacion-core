package com.denys.cupoliquidacion.payments_service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import com.denys.cupoliquidacion.payments_service.application.port.input.RegisterPaymentUseCase;
import com.denys.cupoliquidacion.payments_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.PaymentRepositoryPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.SettlementsPort;
import com.denys.cupoliquidacion.payments_service.application.usecase.PaymentProcessor;
import com.denys.cupoliquidacion.payments_service.application.usecase.PaymentWriter;
import com.denys.cupoliquidacion.payments_service.application.usecase.RegisterPaymentService;
import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentMethod;
import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentStatus;
import com.denys.cupoliquidacion.payments_service.domain.exception.*;
import com.denys.cupoliquidacion.payments_service.domain.model.Payment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegisterPaymentServiceTest {
    @Mock
    PaymentRepositoryPort repo;
    @Mock
    SettlementsPort settlements;
    @Mock
    PaymentWriter writer;
    @Mock
    PaymentProcessor processor;
    @Mock
    AuditPort audit;
    @InjectMocks
    RegisterPaymentService service;

    UUID settlementId = UUID.randomUUID(), actor = UUID.randomUUID(), accountId = UUID.randomUUID();
    BigDecimal importe = new BigDecimal("500");

    private RegisterPaymentUseCase.Command cmd(LocalDate fecha, BigDecimal monto) {
        return new RegisterPaymentUseCase.Command(settlementId, monto, fecha, PaymentMethod.EFECTIVO,
            "recibo 1", actor, "pago-001", "c");
    }

    private SettlementsPort.Info liquidacion(String estado, String saldo) {
        return new SettlementsPort.Info(settlementId, accountId, estado, new BigDecimal(saldo));
    }

    private Payment existente(PaymentStatus st) {
        return new Payment(UUID.randomUUID(), settlementId, accountId, importe, LocalDate.of(2026, 12, 8),
            PaymentMethod.EFECTIVO, null, actor, st, null, "pago-001");
    }

    @Test
    void registraYLuegoProcesa() {
        var aplicado = PaymentFixtures.payment(UUID.randomUUID(), PaymentStatus.APLICADO);
        when(repo.findByKey("pago-001")).thenReturn(Optional.empty());
        when(settlements.find(settlementId)).thenReturn(Optional.of(liquidacion("ABIERTA", "1000")));
        when(writer.insert(any(), eq("c"))).thenReturn(true);
        when(processor.process(any(), eq("API"), eq("c"))).thenReturn(aplicado);

        assertSame(aplicado, service.register(cmd(null, importe)));
        InOrder o = inOrder(writer, processor);
        o.verify(writer).insert(any(), eq("c"));
        o.verify(processor).process(any(), eq("API"), eq("c"));
    }

    @Test
    void elReintentoDeUnPagoAplicadoDevuelveElMismoSinProcesar() {
        var p = existente(PaymentStatus.APLICADO);
        when(repo.findByKey("pago-001")).thenReturn(Optional.of(p));
        assertSame(p, service.register(cmd(null, importe)));
        verifyNoInteractions(processor, settlements);
    }

    @Test
    void elReintentoDeUnPagoPendienteLoReprocesa() {
        var p = existente(PaymentStatus.PENDIENTE);
        when(repo.findByKey("pago-001")).thenReturn(Optional.of(p));
        service.register(cmd(null, importe));
        verify(processor).process(p.id(), "API", "c");
        verify(settlements, never()).find(any());
    }

    @Test
    void elReintentoDeUnPagoRechazadoSeInforma() {
        when(repo.findByKey("pago-001")).thenReturn(Optional.of(existente(PaymentStatus.RECHAZADO)));
        assertThrows(PaymentRejectedException.class, () -> service.register(cmd(null, importe)));
    }

    @Test
    void mismaClaveConOtroImporteEsConflicto() {
        when(repo.findByKey("pago-001")).thenReturn(Optional.of(existente(PaymentStatus.APLICADO)));
        assertThrows(IdempotencyConflictException.class,
            () -> service.register(cmd(null, new BigDecimal("999"))));
    }

    @Test
    void noSeAceptanFechasFuturas() {
        when(repo.findByKey("pago-001")).thenReturn(Optional.empty());
        var manana = LocalDate.now(ZoneId.of("America/Lima")).plusDays(1);
        assertThrows(IllegalArgumentException.class, () -> service.register(cmd(manana, importe)));
        verifyNoInteractions(settlements, writer, processor);
    }

    @Test
    void noSuperaElSaldoDeLaLiquidacion() {                                  // RN-048
        when(repo.findByKey("pago-001")).thenReturn(Optional.empty());
        when(settlements.find(settlementId)).thenReturn(Optional.of(liquidacion("ABIERTA", "300")));
        assertThrows(PaymentExceedsBalanceException.class, () -> service.register(cmd(null, importe)));
        verify(audit).recordRejected(any());
        verifyNoInteractions(writer, processor);
    }

    @Test
    void noSePagaUnaLiquidacionCerrada() {
        when(repo.findByKey("pago-001")).thenReturn(Optional.empty());
        when(settlements.find(settlementId)).thenReturn(Optional.of(liquidacion("CERRADA", "0")));
        assertThrows(SettlementNotPayableException.class, () -> service.register(cmd(null, importe)));
        verifyNoInteractions(writer, processor);
    }

    @Test
    void liquidacionInexistente() {
        when(repo.findByKey("pago-001")).thenReturn(Optional.empty());
        when(settlements.find(settlementId)).thenReturn(Optional.empty());
        assertThrows(SettlementNotFoundException.class, () -> service.register(cmd(null, importe)));
    }
}
