package com.denys.cupoliquidacion.payments_service;

import java.util.Optional;
import java.util.UUID;

import com.denys.cupoliquidacion.payments_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.PaymentRepositoryPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.ReversalRepositoryPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.SettlementsPort;
import com.denys.cupoliquidacion.payments_service.application.usecase.ReversalProcessor;
import com.denys.cupoliquidacion.payments_service.application.usecase.ReversalWriter;
import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentStatus;
import com.denys.cupoliquidacion.payments_service.domain.enums.ReversalStatus;
import com.denys.cupoliquidacion.payments_service.domain.exception.AccountsUnavailableException;
import com.denys.cupoliquidacion.payments_service.domain.exception.ReversalRejectedException;
import com.denys.cupoliquidacion.payments_service.domain.exception.SettlementLockedException;
import com.denys.cupoliquidacion.payments_service.domain.exception.SettlementRejectedException;
import com.denys.cupoliquidacion.payments_service.domain.model.Payment;
import com.denys.cupoliquidacion.payments_service.domain.model.Reversal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReversalProcessorTest {
    @Mock
    ReversalRepositoryPort reversals;
    @Mock
    PaymentRepositoryPort payments;
    @Mock
    SettlementsPort settlements;
    @Mock
    AccountsPort accounts;
    @Mock
    ReversalWriter writer;
    @InjectMocks
    ReversalProcessor processor;

    UUID paymentId = UUID.randomUUID();
    Payment pago = PaymentFixtures.payment(paymentId, PaymentStatus.APLICADO);
    Reversal pendiente = new Reversal(UUID.randomUUID(), paymentId, "x", UUID.randomUUID(), ReversalStatus.PENDIENTE, null);

    @BeforeEach
    void init() {
        lenient().when(reversals.findById(pendiente.id())).thenReturn(Optional.of(pendiente));
        lenient().when(payments.findById(paymentId)).thenReturn(Optional.of(pago));
    }

    @Test
    void primeroLaLiquidacionLuegoLaCuentaYAlFinalCompleta() {
        var movimiento = UUID.randomUUID();
        when(accounts.reverse(pago.accountId(), pago.amount(), pendiente.id(), pago.ledgerEntryId(),
            "reversal-" + pendiente.id())).thenReturn(movimiento);

        processor.process(pendiente.id(), "API", "c");

        InOrder o = inOrder(settlements, accounts, writer);
        o.verify(settlements).reverse(pago.settlementId(), paymentId);
        o.verify(accounts).reverse(any(), any(), any(), any(), any());
        o.verify(writer).complete(pendiente, movimiento, "API", "c");
    }

    @Test
    void siLaLiquidacionYaNoLoPermiteSeRechazaSinTocarLaCuenta() {
        doThrow(new SettlementRejectedException()).when(settlements).reverse(any(), any());
        assertThrows(SettlementLockedException.class, () -> processor.process(pendiente.id(), "API", "c"));
        verifyNoInteractions(accounts);
        verify(writer).reject(eq(pendiente), any(), eq("API"), eq("c"));
    }

    @Test
    void siCuentasRechazaLaReversionQuedaPendienteParaRevisarla() {
        when(accounts.reverse(any(), any(), any(), any(), any())).thenThrow(new ReversalRejectedException());
        assertThrows(ReversalRejectedException.class, () -> processor.process(pendiente.id(), "API", "c"));
        verify(writer, never()).complete(any(), any(), any(), any());
        verify(writer, never()).reject(any(), any(), any(), any());
    }

    @Test
    void siCuentasNoRespondeSeReintentaDespues() {
        when(accounts.reverse(any(), any(), any(), any(), any())).thenThrow(new AccountsUnavailableException());
        assertThrows(AccountsUnavailableException.class, () -> processor.process(pendiente.id(), "SCHEDULER", "c"));
        verify(writer, never()).complete(any(), any(), any(), any());
    }

    @Test
    void unaReversionYaResueltaNoSeReprocesa() {
        var hecha = new Reversal(pendiente.id(), paymentId, "x", UUID.randomUUID(), ReversalStatus.COMPLETADA, UUID.randomUUID());
        when(reversals.findById(pendiente.id())).thenReturn(Optional.of(hecha));
        processor.process(pendiente.id(), "SCHEDULER", "c");
        verifyNoInteractions(settlements, accounts, writer);
    }
}
