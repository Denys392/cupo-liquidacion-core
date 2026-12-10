package com.denys.cupoliquidacion.settlements_service;

import com.denys.cupoliquidacion.settlements_service.domain.enums.GenerationType;
import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.enums.PaymentStatus;
import com.denys.cupoliquidacion.settlements_service.domain.enums.SourceType;
import com.denys.cupoliquidacion.settlements_service.domain.exception.InvalidPeriodException;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;
import com.denys.cupoliquidacion.settlements_service.domain.model.SettlementItem;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SettlementTest {
    private SettlementItem item(SourceType t, String amount) {
        return new SettlementItem(UUID.randomUUID(), UUID.randomUUID(), t, UUID.randomUUID(), new BigDecimal(amount));
    }

    @Test
    void laSemanaDebeEmpezarUnLunes() {                                      // RN-026
        assertThrows(InvalidPeriodException.class,
            () -> Settlement.endOf(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 20)));
    }

    @Test
    void laSemanaDebeHaberTerminado() {
        assertThrows(InvalidPeriodException.class,
            () -> Settlement.endOf(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8)));
    }

    @Test
    void devuelveElDomingoDeLaSemana() {
        assertEquals(LocalDate.of(2026, 12, 6),
            Settlement.endOf(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 6)));
    }

    @Test
    void elNetoEsCargosMenosAjustes() {                                      // caso: 1,100 + 600 - 150
        var s = Settlement.generate(UUID.randomUUID(), LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 6),
            GenerationType.MANUAL, UUID.randomUUID(),
            List.of(item(SourceType.CARGO, "1100"), item(SourceType.CARGO, "600"), item(SourceType.AJUSTE, "150")));
        assertEquals(0, new BigDecimal("1700").compareTo(s.grossAmount()));
        assertEquals(0, new BigDecimal("150").compareTo(s.adjustmentsAmount()));
        assertEquals(0, new BigDecimal("1550").compareTo(s.netAmount()));
        assertEquals(0, new BigDecimal("1550").compareTo(s.outstandingAmount()));
        assertEquals(OperationalStatus.ABIERTA, s.status());
        assertEquals(PaymentStatus.PENDIENTE, s.paymentStatus());
    }

    @Test
    void sinSaldoNaceComoPagada() {
        var s = Settlement.generate(UUID.randomUUID(), LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 6),
            GenerationType.MANUAL, null, List.of(item(SourceType.CARGO, "100"), item(SourceType.AJUSTE, "100")));
        assertEquals(PaymentStatus.PAGADA, s.paymentStatus());
    }
}
