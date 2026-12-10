package com.denys.cupoliquidacion.payments_service;

import java.util.Optional;
import java.util.UUID;

import com.denys.cupoliquidacion.payments_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.PaymentRepositoryPort;
import com.denys.cupoliquidacion.payments_service.application.port.output.SettlementsPort;
import com.denys.cupoliquidacion.payments_service.application.usecase.PaymentProcessor;
import com.denys.cupoliquidacion.payments_service.application.usecase.PaymentWriter;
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
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentProcessorTest {
    @Mock
    PaymentRepositoryPort repo;
    @Mock
    SettlementsPort settlements;
    @Mock
    AccountsPort accounts;
    @Mock
    PaymentWriter writer;
    @InjectMocks
    PaymentProcessor processor;

    UUID id = UUID.randomUUID();
    Payment pendiente = PaymentFixtures.payment(id, PaymentStatus.PENDIENTE);
    Payment aplicado = PaymentFixtures.payment(id, PaymentStatus.APLICADO);
    String key = "payment-" + id;

    @Test
    void primeroLaLiquidacionLuegoLaCuentaYAlFinalCompleta() {
        var movimiento = UUID.randomUUID();
        when(repo.findById(id)).thenReturn(Optional.of(pendiente), Optional.of(aplicado));
        when(accounts.credit(pendiente.accountId(), pendiente.amount(), id, key)).thenReturn(movimiento);

        assertSame(aplicado, processor.process(id, "API", "c"));

        InOrder o = inOrder(settlements, accounts, writer);
        o.verify(settlements).apply(pendiente.settlementId(), id, pendiente.amount());
        o.verify(accounts).credit(pendiente.accountId(), pendiente.amount(), id, key);
        o.verify(writer).complete(pendiente, movimiento, "API", "c");
    }

    @Test
    void unPagoYaResueltoNoSeReprocesa() {
        when(repo.findById(id)).thenReturn(Optional.of(aplicado));
        processor.process(id, "SCHEDULER", "c");
        verifyNoInteractions(settlements, accounts, writer);
    }

    @Test
    void siLaLiquidacionRechazaNoSeTocaLaCuenta() {
        when(repo.findById(id)).thenReturn(Optional.of(pendiente));
        doThrow(new SettlementRejectedException()).when(settlements).apply(any(), any(), any());

        assertThrows(PaymentExceedsBalanceException.class, () -> processor.process(id, "API", "c"));
        verifyNoInteractions(accounts);
        verify(writer).reject(eq(pendiente), any(), eq("API"), eq("c"));
    }

    @Test
    void siCuentasNoRespondeElPagoSigueEnPendiente() {
        when(repo.findById(id)).thenReturn(Optional.of(pendiente));
        when(accounts.credit(any(), any(), any(), any())).thenThrow(new AccountsUnavailableException());

        assertThrows(AccountsUnavailableException.class, () -> processor.process(id, "API", "c"));
        verify(writer, never()).complete(any(), any(), any(), any());
        verify(writer, never()).reject(any(), any(), any(), any());
    }

    @Test
    void siCuentasRechazaSeCompensaLaLiquidacion() {
        when(repo.findById(id)).thenReturn(Optional.of(pendiente));
        when(accounts.credit(any(), any(), any(), any())).thenThrow(new CreditRejectedException());

        assertThrows(CreditRejectedException.class, () -> processor.process(id, "API", "c"));
        InOrder o = inOrder(settlements, writer);
        o.verify(settlements).reverse(pendiente.settlementId(), id);        // deshace lo aplicado
        o.verify(writer).reject(eq(pendiente), any(), eq("API"), eq("c"));
    }

    @Test
    void siLaCompensacionNoPuedeHacerseNoSeRechazaAunque() {
        when(repo.findById(id)).thenReturn(Optional.of(pendiente));
        when(accounts.credit(any(), any(), any(), any())).thenThrow(new CreditRejectedException());
        doThrow(new SettlementsUnavailableException()).when(settlements).reverse(any(), any());

        assertThrows(SettlementsUnavailableException.class, () -> processor.process(id, "API", "c"));
        verify(writer, never()).reject(any(), any(), any(), any());          // sigue PENDIENTE: se reintenta
    }
}
