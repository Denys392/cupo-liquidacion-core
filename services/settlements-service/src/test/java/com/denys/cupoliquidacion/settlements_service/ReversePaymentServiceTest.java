package com.denys.cupoliquidacion.settlements_service;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import com.denys.cupoliquidacion.settlements_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.settlements_service.application.port.output.SettlementRepositoryPort;
import com.denys.cupoliquidacion.settlements_service.application.usecase.ReversePaymentService;
import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.exception.AppliedPaymentNotFoundException;
import com.denys.cupoliquidacion.settlements_service.domain.exception.InvalidStateException;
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
class ReversePaymentServiceTest {
    @Mock
    SettlementRepositoryPort repo;
    @Mock
    AuditPort audit;
    @InjectMocks
    ReversePaymentService service;

    UUID id = UUID.randomUUID(), pagoId = UUID.randomUUID();
    BigDecimal importe = new BigDecimal("500");

    @Test
    void liberaElImporteYMarcaElPago() {
        when(repo.findById(id)).thenReturn(Optional.of(SettlementFixtures.settlement(id, OperationalStatus.ABIERTA, "100")),
            Optional.of(SettlementFixtures.settlement(id, OperationalStatus.ABIERTA, "600")));
        when(repo.findPayment(pagoId)).thenReturn(Optional.of(new SettlementRepositoryPort.PaymentRecord(id, importe, false)));
        when(repo.markPaymentReversed(pagoId)).thenReturn(true);
        when(repo.releasePayment(id, importe)).thenReturn(true);

        service.reverse(id, pagoId, "c");
        verify(repo).releasePayment(id, importe);
        verify(audit).record(any());
    }

    @Test
    void revertirDosVecesNoLiberaDosVeces() {
        var l = SettlementFixtures.settlement(id, OperationalStatus.ABIERTA, "100");
        when(repo.findById(id)).thenReturn(Optional.of(l));
        when(repo.findPayment(pagoId)).thenReturn(Optional.of(new SettlementRepositoryPort.PaymentRecord(id, importe, true)));
        assertSame(l, service.reverse(id, pagoId, "c"));
        verify(repo, never()).releasePayment(any(), any());
    }

    @Test
    void enUnaLiquidacionCerradaNoSeRevierte() {
        when(repo.findById(id)).thenReturn(Optional.of(SettlementFixtures.settlement(id, OperationalStatus.CERRADA, "0")));
        when(repo.findPayment(pagoId)).thenReturn(Optional.of(new SettlementRepositoryPort.PaymentRecord(id, importe, false)));
        assertThrows(InvalidStateException.class, () -> service.reverse(id, pagoId, "c"));
        verify(audit).recordRejected(any());
        verify(repo, never()).markPaymentReversed(any());
    }

    @Test
    void unPagoDeOtraLiquidacionNoExiste() {
        when(repo.findById(id)).thenReturn(Optional.of(SettlementFixtures.settlement(id, OperationalStatus.ABIERTA, "100")));
        when(repo.findPayment(pagoId)).thenReturn(Optional.of(
            new SettlementRepositoryPort.PaymentRecord(UUID.randomUUID(), importe, false)));
        assertThrows(AppliedPaymentNotFoundException.class, () -> service.reverse(id, pagoId, "c"));
    }
}
