package com.denys.cupoliquidacion.payments_service;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import com.denys.cupoliquidacion.payments_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.PaymentRepositoryPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.ReversalRepositoryPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.SettlementsPort;
import com.denys.cupoliquidacion.payments_service.application.usecase.ReversalProcessor;
import com.denys.cupoliquidacion.payments_service.application.usecase.ReversalWriter;
import com.denys.cupoliquidacion.payments_service.application.usecase.ReversePaymentService;
import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentStatus;
import com.denys.cupoliquidacion.payments_service.domain.enums.ReversalStatus;
import com.denys.cupoliquidacion.payments_service.domain.exception.PaymentNotFoundException;
import com.denys.cupoliquidacion.payments_service.domain.exception.PaymentNotReversibleException;
import com.denys.cupoliquidacion.payments_service.domain.exception.SettlementLockedException;
import com.denys.cupoliquidacion.payments_service.domain.model.Payment;
import com.denys.cupoliquidacion.payments_service.domain.model.Reversal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReversePaymentServiceTest {
    @Mock
    PaymentRepositoryPort payments;
    @Mock
    ReversalRepositoryPort reversals;
    @Mock
    SettlementsPort settlements;
    @Mock
    ReversalWriter writer;
    @Mock
    ReversalProcessor processor;
    @Mock
    AuditPort audit;
    @InjectMocks
    ReversePaymentService service;

    UUID paymentId = UUID.randomUUID(), actor = UUID.randomUUID();

    private Reversal reversion(ReversalStatus st) {
        return new Reversal(UUID.randomUUID(), paymentId, "error de monto", actor, st, null);
    }

    private SettlementsPort.Info liquidacion(Payment p, String estado) {
        return new SettlementsPort.Info(p.settlementId(), p.accountId(), estado, new BigDecimal("100"));
    }

    @Test
    void soloSeRevierteUnPagoAplicado() {
        when(payments.findById(paymentId)).thenReturn(Optional.of(PaymentFixtures.payment(paymentId, PaymentStatus.PENDIENTE)));
        when(reversals.findActiveByPayment(paymentId)).thenReturn(Optional.empty());
        assertThrows(PaymentNotReversibleException.class, () -> service.reverse(paymentId, "x", actor, "c"));
        verify(audit).recordRejected(any());
        verifyNoInteractions(writer, processor);
    }

    @Test
    void enUnaLiquidacionCerradaNoSeRevierte() {
        var p = PaymentFixtures.payment(paymentId, PaymentStatus.APLICADO);
        when(payments.findById(paymentId)).thenReturn(Optional.of(p));
        when(reversals.findActiveByPayment(paymentId)).thenReturn(Optional.empty());
        when(settlements.find(p.settlementId())).thenReturn(Optional.of(liquidacion(p, "CERRADA")));
        assertThrows(SettlementLockedException.class, () -> service.reverse(paymentId, "x", actor, "c"));
        verifyNoInteractions(writer, processor);
    }

    @Test
    void unaReversionCompletadaEsIdempotente() {
        var hecha = reversion(ReversalStatus.COMPLETADA);
        when(payments.findById(paymentId)).thenReturn(Optional.of(PaymentFixtures.payment(paymentId, PaymentStatus.REVERTIDO)));
        when(reversals.findActiveByPayment(paymentId)).thenReturn(Optional.of(hecha));
        assertSame(hecha, service.reverse(paymentId, "x", actor, "c"));
        verifyNoInteractions(writer, processor);
    }

    @Test
    void unaReversionPendienteSeContinua() {
        var pendiente = reversion(ReversalStatus.PENDIENTE);
        when(payments.findById(paymentId)).thenReturn(Optional.of(PaymentFixtures.payment(paymentId, PaymentStatus.APLICADO)));
        when(reversals.findActiveByPayment(paymentId)).thenReturn(Optional.of(pendiente));
        service.reverse(paymentId, "x", actor, "c");
        verify(processor).process(pendiente.id(), "API", "c");
        verify(writer, never()).insert(any(), any());
    }

    @Test
    void creaLaReversionYLaProcesa() {
        var p = PaymentFixtures.payment(paymentId, PaymentStatus.APLICADO);
        when(payments.findById(paymentId)).thenReturn(Optional.of(p));
        when(reversals.findActiveByPayment(paymentId)).thenReturn(Optional.empty());
        when(settlements.find(p.settlementId())).thenReturn(Optional.of(liquidacion(p, "ABIERTA")));
        when(writer.insert(any(), eq("c"))).thenReturn(true);

        service.reverse(paymentId, "error de monto", actor, "c");

        var creada = ArgumentCaptor.forClass(Reversal.class);
        verify(writer).insert(creada.capture(), eq("c"));
        assertEquals(ReversalStatus.PENDIENTE, creada.getValue().status());
        verify(processor).process(creada.getValue().id(), "API", "c");
    }

    @Test
    void pagoInexistente() {
        when(payments.findById(paymentId)).thenReturn(Optional.empty());
        assertThrows(PaymentNotFoundException.class, () -> service.reverse(paymentId, "x", actor, "c"));
    }
}
