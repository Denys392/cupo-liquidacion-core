package com.denys.cupoliquidacion.adjustments_service;

import com.denys.cupoliquidacion.adjustments_service.application.port.output.AccountsPort;
import com.denys.cupoliquidacion.adjustments_service.application.port.output.AdjustmentRepositoryPort;
import com.denys.cupoliquidacion.adjustments_service.application.port.output.AuditPort;
import com.denys.cupoliquidacion.adjustments_service.application.usecase.ApproveAdjustmentService;
import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentStatus;
import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentType;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.AccountsUnavailableException;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.CreditRejectedException;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.InvalidDecisionException;
import com.denys.cupoliquidacion.adjustments_service.domain.exception.SelfApprovalException;
import com.denys.cupoliquidacion.adjustments_service.domain.model.Adjustment;
import com.denys.cupoliquidacion.adjustments_service.domain.model.AdjustmentItem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApproveAdjustmentServiceTest {
    @Mock
    AdjustmentRepositoryPort repo;
    @Mock
    AccountsPort accounts;
    @Mock
    AuditPort audit;
    @InjectMocks
    ApproveAdjustmentService service;

    UUID id = UUID.randomUUID(), solicitante = UUID.randomUUID(), supervisor = UUID.randomUUID();

    private Adjustment ajuste(AdjustmentStatus status) {
        var item = new AdjustmentItem(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
            new BigDecimal("5"), new BigDecimal("30.00"));              // 5 x 30 = 150
        return new Adjustment(id, UUID.randomUUID(), UUID.randomUUID(), AdjustmentType.MERMA,
            "sacos dañados", status, solicitante, List.of(item), null);
    }

    @Test
    void elSolicitanteNoPuedeAprobarSuPropiaSolicitud() {
        when(repo.findById(id)).thenReturn(Optional.of(ajuste(AdjustmentStatus.PENDIENTE)));
        assertThrows(SelfApprovalException.class, () -> service.approve(id, "ok", solicitante, "c"));
        verify(audit).record(eq("c"), eq(solicitante), eq("APPROVE_ADJUSTMENT"), eq(id), eq("REJECTED"), any());
        verifyNoInteractions(accounts);
    }

    @Test
    void unaSolicitudYaAprobadaNoAbonaDosVeces() {                           // RN-025
        var aprobada = ajuste(AdjustmentStatus.APROBADA);
        when(repo.findById(id)).thenReturn(Optional.of(aprobada));
        assertSame(aprobada, service.approve(id, "ok", supervisor, "c"));
        verifyNoInteractions(accounts);
    }

    @Test
    void soloSeApruebaLoPendiente() {
        when(repo.findById(id)).thenReturn(Optional.of(ajuste(AdjustmentStatus.RECHAZADA)));
        assertThrows(InvalidDecisionException.class, () -> service.approve(id, "ok", supervisor, "c"));
        verifyNoInteractions(accounts);
    }

    @Test
    void aprobacionNormalAbonaUnaVezConLaClaveDeLaSolicitud() {
        var movimiento = UUID.randomUUID();
        var pendiente = ajuste(AdjustmentStatus.PENDIENTE);
        when(repo.findById(id)).thenReturn(Optional.of(pendiente), Optional.of(ajuste(AdjustmentStatus.APROBADA)));
        when(repo.markApproveRequested(id, supervisor, "ok")).thenReturn(true);
        when(accounts.credit(pendiente.accountId(), new BigDecimal("150.00"), id, "adjustment-" + id))
            .thenReturn(movimiento);

        var r = service.approve(id, "ok", supervisor, "c");

        assertEquals(AdjustmentStatus.APROBADA, r.status());
        verify(repo).complete(id, movimiento);
    }

    @Test
    void siCuentasRechazaSeLiberaLaIntencion() {
        when(repo.findById(id)).thenReturn(Optional.of(ajuste(AdjustmentStatus.PENDIENTE)));
        when(repo.markApproveRequested(id, supervisor, "ok")).thenReturn(true);
        when(accounts.credit(any(), any(), any(), any())).thenThrow(new CreditRejectedException());

        assertThrows(CreditRejectedException.class, () -> service.approve(id, "ok", supervisor, "c"));
        verify(repo).clearApproveRequested(id);
        verify(repo, never()).complete(any(), any());
    }

    @Test
    void siCuentasNoRespondeLaIntencionQuedaParaElRecuperador() {
        when(repo.findById(id)).thenReturn(Optional.of(ajuste(AdjustmentStatus.PENDIENTE)));
        when(repo.markApproveRequested(id, supervisor, "ok")).thenReturn(true);
        when(accounts.credit(any(), any(), any(), any())).thenThrow(new AccountsUnavailableException());

        assertThrows(AccountsUnavailableException.class, () -> service.approve(id, "ok", supervisor, "c"));
        verify(repo, never()).clearApproveRequested(any());
        verify(repo, never()).complete(any(), any());
    }
}
