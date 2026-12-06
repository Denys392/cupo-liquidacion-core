package com.denys.cupoliquidacion.accounts_service.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

public record CustomerAccount(UUID id, String customerName, String documentNumber,
                              BigDecimal creditLimit, BigDecimal outstandingDebt, String status) {
    public BigDecimal availableCredit() {
        return creditLimit.subtract(outstandingDebt);
    }
}
