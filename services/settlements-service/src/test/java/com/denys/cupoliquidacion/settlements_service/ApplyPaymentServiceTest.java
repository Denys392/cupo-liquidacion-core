package com.denys.cupoliquidacion.settlements_service;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import com.denys.cupoliquidacion.settlements_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.settlements_service.application.port.output.SettlementRepositoryPort;
import com.denys.cupoliquidacion.settlements_service.application.usecase.ApplyPaymentService;
import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.exception.IdempotencyConflictException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.InvalidStateException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.PaymentExceedsBalanceException;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplyPaymentServiceTest {
    @Mock
    SettlementRepositoryPort repo;
    @Mock
    AuditPort audit;
    @InjectMocks
    ApplyPaymentService service;

    UUID id = UUID.randomUUID(), pagoId = UUID.randomUUID();
    BigDecimal importe = new BigDecimal("400");

    private Settlement liquidacion(OperationalStatus st, String saldo) {
        return SettlementFixtures.settlement(id, st, saldo);
    }

    @Test
    void aplicaElPagoYLoAudita() {
        var despues = liquidacion(OperationalStatus.ABIERTA, "600");
        when(repo.findById(id)).thenReturn(Optional.of(liquidacion(OperationalStatus.ABIERTA, "1000")),
            Optional.of(despues));
        when(repo.findPayment(pagoId)).thenReturn(Optional.empty());
        when(repo.registerPayment(pagoId, id, importe)).thenReturn(true);
        when(repo.applyPayment(id, importe)).thenReturn(true);

        assertSame(despues, service.apply(id, pagoId, importe, "c"));
        verify(audit).record(any());
    }

    @Test
    void elMismoPagoDosVecesNoSeAplicaDosVeces() {
        var l = liquidacion(OperationalStatus.ABIERTA, "600");
        when(repo.findById(id)).thenReturn(Optional.of(l));
        when(repo.findPayment(pagoId)).thenReturn(Optional.of(new SettlementRepositoryPort.PaymentRecord(id, importe, false)));

        assertSame(l, service.apply(id, pagoId, importe, "c"));
        verify(repo, never()).registerPayment(any(), any(), any());
        verify(repo, never()).applyPayment(any(), any());
    }

    @Test
    void mismaClaveConOtroImporteEsConflicto() {
        when(repo.findById(id)).thenReturn(Optional.of(liquidacion(OperationalStatus.ABIERTA, "600")));
        when(repo.findPayment(pagoId)).thenReturn(Optional.of(
            new SettlementRepositoryPort.PaymentRecord(id, new BigDecimal("500"), false)));
        assertThrows(IdempotencyConflictException.class, () -> service.apply(id, pagoId, importe, "c"));
    }

    @Test
    void unPagoRevertidoNoSeVuelveAAplicar() {
        when(repo.findById(id)).thenReturn(Optional.of(liquidacion(OperationalStatus.ABIERTA, "600")));
        when(repo.findPayment(pagoId)).thenReturn(Optional.of(new SettlementRepositoryPort.PaymentRecord(id, importe, true)));
        assertThrows(IdempotencyConflictException.class, () -> service.apply(id, pagoId, importe, "c"));
    }

    @Test
    void noAceptaMasQueElSaldo() {                                           // RN-048
        when(repo.findById(id)).thenReturn(Optional.of(liquidacion(OperationalStatus.ABIERTA, "300")));
        when(repo.findPayment(pagoId)).thenReturn(Optional.empty());
        assertThrows(PaymentExceedsBalanceException.class, () -> service.apply(id, pagoId, importe, "c"));
        verify(audit).recordRejected(any());
        verify(repo, never()).registerPayment(any(), any(), any());
    }

    @Test
    void noAceptaPagosEnUnaLiquidacionCerrada() {
        when(repo.findById(id)).thenReturn(Optional.of(liquidacion(OperationalStatus.CERRADA, "0")));
        when(repo.findPayment(pagoId)).thenReturn(Optional.empty());
        assertThrows(InvalidStateException.class, () -> service.apply(id, pagoId, importe, "c"));
    }

    @Test
    void siSeAgotaElSaldoEnLaCarreraSeRechaza() {
        when(repo.findById(id)).thenReturn(Optional.of(liquidacion(OperationalStatus.ABIERTA, "1000")));
        when(repo.findPayment(pagoId)).thenReturn(Optional.empty());
        when(repo.registerPayment(pagoId, id, importe)).thenReturn(true);
        when(repo.applyPayment(id, importe)).thenReturn(false);
        assertThrows(PaymentExceedsBalanceException.class, () -> service.apply(id, pagoId, importe, "c"));
        verify(audit).recordRejected(any());
    }
}
