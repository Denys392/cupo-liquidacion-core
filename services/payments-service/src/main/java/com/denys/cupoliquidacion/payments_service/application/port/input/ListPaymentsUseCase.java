package com.denys.cupoliquidacion.payments_service.application.port.input;

import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentStatus;
import com.denys.cupoliquidacion.payments_service.domain.model.PageResult;
import com.denys.cupoliquidacion.payments_service.domain.model.Payment;

import java.util.UUID;

public interface ListPaymentsUseCase {
    PageResult<Payment> list(UUID settlementId, PaymentStatus status, int page, int size);
}
