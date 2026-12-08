package com.denys.cupoliquidacion.settlements_service.domain.model;

import com.denys.cupoliquidacion.settlements_service.domain.enums.GenerationType;
import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.enums.PaymentStatus;
import com.denys.cupoliquidacion.settlements_service.domain.enums.SourceType;
import com.denys.cupoliquidacion.settlements_service.domain.exception.InvalidPeriodException;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record Settlement(UUID id, UUID accountId, LocalDate periodStart, LocalDate periodEnd,
                         GenerationType generationType, OperationalStatus status,
                         PaymentStatus paymentStatus, BigDecimal grossAmount,
                         BigDecimal adjustmentsAmount, BigDecimal netAmount,
                         BigDecimal paidAmount, BigDecimal outstandingAmount,
                         UUID generatedBy, List<SettlementItem> items) {

    public static LocalDate endOf(LocalDate start, LocalDate today) {
        if (start.getDayOfWeek() != DayOfWeek.MONDAY)
            throw new InvalidPeriodException("La semana debe empezar un lunes.");
        LocalDate end = start.plusDays(6);
        if (end.isAfter(today))
            throw new InvalidPeriodException("La semana aún no termina.");
        return end;
    }

    public static Settlement generate(UUID accountId, LocalDate start, LocalDate end,
                                      GenerationType type, UUID by, List<SettlementItem> items) {
        BigDecimal gross = sum(items, SourceType.CARGO);
        BigDecimal adjustments = sum(items, SourceType.AJUSTE);
        BigDecimal net = gross.subtract(adjustments);
        return new Settlement(UUID.randomUUID(), accountId, start, end, type,
            OperationalStatus.ABIERTA,
            net.signum() <= 0 ? PaymentStatus.PAGADA : PaymentStatus.PENDIENTE,
            gross, adjustments, net, BigDecimal.ZERO, net, by, List.copyOf(items));
    }

    private static BigDecimal sum(List<SettlementItem> items, SourceType type) {
        return items.stream().filter(i -> i.sourceType() == type)
            .map(SettlementItem::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
